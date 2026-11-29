
package com.logicflow.estoque;

import com.logicflow.common.BusinessException;
import com.logicflow.estoque.EstoqueDtos.*;
import com.logicflow.security.AuthUser;
import com.logicflow.user.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstoqueService {

    private final ProdutoRepository produtos;
    private final LoteEstoqueRepository lotes;
    private final MovimentacaoRepository movimentacoes;
    private final QRCodeRepository qrCodes;
    private final UserRepository users;

    public EstoqueService(
            ProdutoRepository produtos,
            LoteEstoqueRepository lotes,
            MovimentacaoRepository movimentacoes,
            QRCodeRepository qrCodes,
            UserRepository users) {

        this.produtos = produtos;
        this.lotes = lotes;
        this.movimentacoes = movimentacoes;
        this.qrCodes = qrCodes;
        this.users = users;
    }

    @Transactional
    public ProdutoResponse criarProduto(
            AuthUser auth, ProdutoRequest r) {

        String sku = r.sku().trim();

        if (produtos.existsByProprietarioIdAndSku(
                auth.id(), sku)) {
            throw BusinessException.conflito(
                    "Já existe um produto com esse SKU.");
        }

        Produto produto = new Produto(
                users.getReferenceById(auth.id()),
                r.nome().trim(),
                sku,
                limpar(r.descricao()),
                r.estoqueMinimo()
        );

        try {
            return produtoResponse(
                    produtos.saveAndFlush(produto));
        } catch (DataIntegrityViolationException e) {
            throw BusinessException.conflito(
                    "Não foi possível cadastrar o produto.");
        }
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarProdutos(AuthUser auth) {

        return produtos.findByProprietarioId(auth.id())
                .stream()
                .map(this::produtoResponse)
                .toList();
    }

    @Transactional
    public LoteResponse criarLote(
            AuthUser auth, LoteRequest r) {

        Produto produto = produtos
                .findByIdAndProprietarioId(
                        r.produtoId(), auth.id())
                .orElseThrow(() ->
                        BusinessException.naoEncontrado(
                                "Produto não encontrado."));

        String codigo = r.codigo().trim();

        if (lotes.existsByCodigo(codigo)) {
            throw BusinessException.conflito(
                    "Código de lote já cadastrado.");
        }

        LoteEstoque lote = new LoteEstoque(produto, codigo);

        try {
            lote = lotes.saveAndFlush(lote);
        } catch (DataIntegrityViolationException e) {
            throw BusinessException.conflito(
                    "Não foi possível cadastrar o lote.");
        }

        QRCode qrCode = qrCodes.save(new QRCode(lote));

        if (r.quantidadeInicial() > 0) {

            lote.adicionarQuantidade(r.quantidadeInicial());

            movimentacoes.save(new Movimentacao(
                    lote,
                    users.getReferenceById(auth.id()),
                    Movimentacao.Tipo.ENTRADA,
                    r.quantidadeInicial(),
                    "Entrada inicial do lote"
            ));
        }

        return loteResponse(lote, qrCode);
    }

    @Transactional(readOnly = true)
    public List<LoteResponse> listarLotes(AuthUser auth) {

        return lotes.findByProdutoProprietarioId(auth.id())
                .stream()
                .map(lote -> loteResponse(
                        lote, buscarQR(auth, lote.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public LoteResponse buscarLote(AuthUser auth, Long id) {

        LoteEstoque lote = buscarLoteInterno(auth, id);

        return loteResponse(lote, buscarQR(auth, id));
    }

    @Transactional
    public MovimentacaoResponse movimentar(
            AuthUser auth,
            Long loteId,
            MovimentacaoRequest r) {

        LoteEstoque lote = lotes
                .buscarParaMovimentacao(loteId, auth.id())
                .orElseThrow(() ->
                        BusinessException.naoEncontrado(
                                "Lote não encontrado."));

        if (r.quantidade() <= 0) {
            throw BusinessException.invalido(
                    "A quantidade deve ser maior que zero.");
        }

        if (r.tipo() == Movimentacao.Tipo.ENTRADA) {

            try {
                lote.adicionarQuantidade(r.quantidade());
            } catch (ArithmeticException e) {
                throw BusinessException.invalido(
                        "Limite de quantidade excedido.");
            }

        } else if (r.tipo() == Movimentacao.Tipo.SAIDA) {

            if (r.quantidade() > lote.getQuantidade()) {
                throw BusinessException.conflito(
                        "Estoque insuficiente.");
            }

            lote.removerQuantidade(r.quantidade());

        } else {
            throw BusinessException.invalido(
                    "Tipo de movimentação inválido.");
        }

        Movimentacao movimentacao = new Movimentacao(
                lote,
                users.getReferenceById(auth.id()),
                r.tipo(),
                r.quantidade(),
                limpar(r.observacao())
        );

        return movimentacaoResponse(
                movimentacoes.save(movimentacao));
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarMovimentacoes(
            AuthUser auth, Long loteId) {

        buscarLoteInterno(auth, loteId);

        return movimentacoes
                .findByLoteIdAndLoteProdutoProprietarioIdOrderByCriadoEmDesc(
                        loteId, auth.id())
                .stream()
                .map(this::movimentacaoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarTodasMovimentacoes(
            AuthUser auth) {

        return movimentacoes
                .findByLoteProdutoProprietarioIdOrderByCriadoEmDesc(
                        auth.id())
                .stream()
                .map(this::movimentacaoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public QRCodeResponse obterQRCode(
            AuthUser auth, Long loteId) {

        QRCode qr = buscarQR(auth, loteId);

        return new QRCodeResponse(
                qr.getLote().getId(),
                qr.getCodigo(),
                qr.getCriadoEm()
        );
    }

    @Transactional(readOnly = true)
    public LoteResponse buscarPorQRCode(
            AuthUser auth, String codigo) {

        QRCode qr = qrCodes
                .findByCodigoAndLoteProdutoProprietarioId(
                        codigo, auth.id())
                .orElseThrow(() ->
                        BusinessException.naoEncontrado(
                                "QR Code não encontrado."));

        return loteResponse(qr.getLote(), qr);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(AuthUser auth) {

        List<Produto> listaProdutos =
                produtos.findByProprietarioId(auth.id());

        List<LoteEstoque> listaLotes =
                lotes.findByProdutoProprietarioId(auth.id());

        long totalUnidades = listaLotes.stream()
                .mapToLong(LoteEstoque::getQuantidade)
                .sum();

        Map<Long, Long> saldoPorProduto = listaLotes.stream()
                .collect(Collectors.groupingBy(
                        lote -> lote.getProduto().getId(),
                        Collectors.summingLong(
                                LoteEstoque::getQuantidade)
                ));

        long estoqueBaixo = listaProdutos.stream()
                .filter(produto ->
                        saldoPorProduto.getOrDefault(
                                produto.getId(), 0L)
                        <= produto.getEstoqueMinimo())
                .count();

        return new DashboardResponse(
                listaProdutos.size(),
                listaLotes.size(),
                totalUnidades,
                estoqueBaixo
        );
    }

    private LoteEstoque buscarLoteInterno(
            AuthUser auth, Long id) {

        return lotes
                .findByIdAndProdutoProprietarioId(id, auth.id())
                .orElseThrow(() ->
                        BusinessException.naoEncontrado(
                                "Lote não encontrado."));
    }

    private QRCode buscarQR(AuthUser auth, Long loteId) {

        return qrCodes
                .findByLoteIdAndLoteProdutoProprietarioId(
                        loteId, auth.id())
                .orElseThrow(() ->
                        BusinessException.naoEncontrado(
                                "QR Code não encontrado."));
    }

    private ProdutoResponse produtoResponse(Produto p) {

        return new ProdutoResponse(
                p.getId(),
                p.getNome(),
                p.getSku(),
                p.getDescricao(),
                p.getEstoqueMinimo(),
                p.getCriadoEm()
        );
    }

    private LoteResponse loteResponse(
            LoteEstoque lote, QRCode qr) {

        return new LoteResponse(
                lote.getId(),
                lote.getProduto().getId(),
                lote.getProduto().getNome(),
                lote.getCodigo(),
                lote.getQuantidade(),
                qr.getCodigo(),
                lote.getCriadoEm()
        );
    }

    private MovimentacaoResponse movimentacaoResponse(
            Movimentacao m) {

        return new MovimentacaoResponse(
                m.getId(),
                m.getLote().getId(),
                m.getTipo(),
                m.getQuantidade(),
                m.getObservacao(),
                m.getCriadoEm()
        );
    }

    private String limpar(String valor) {

        return valor == null || valor.isBlank()
                ? null : valor.trim();
    }
}
