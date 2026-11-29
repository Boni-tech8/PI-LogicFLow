
package com.logicflow.estoque;

import com.logicflow.common.BusinessException;
import com.logicflow.estoque.EstoqueDtos.*;
import com.logicflow.security.AuthUser;
import com.logicflow.user.Role;
import com.logicflow.user.User;
import com.logicflow.user.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private LoteEstoqueRepository lotes;

    @Mock
    private MovimentacaoRepository movimentacoes;

    @Mock
    private QRCodeRepository qrCodes;

    @Mock
    private UserRepository users;

    @InjectMocks
    private EstoqueService service;

    private AuthUser auth;
    private User usuario;
    private Produto produto;
    private LoteEstoque lote;

    @BeforeEach
    void configurar() {

        auth = new AuthUser(
                1L,
                Role.CONFECCAO,
                "Usuario Teste"
        );

        usuario = mock(User.class);

        produto = new Produto(
                usuario,
                "Camisa",
                "CAM001",
                "Camisa de algodao",
                10
        );

        ReflectionTestUtils.setField(produto, "id", 1L);

        lote = new LoteEstoque(produto, "LOTE001");

        ReflectionTestUtils.setField(lote, "id", 1L);

        lote.adicionarQuantidade(100);
    }

    @Test
    void deveCadastrarProduto() {

        when(users.getReferenceById(1L))
                .thenReturn(usuario);

        when(produtos.saveAndFlush(any(Produto.class)))
                .thenAnswer(invocacao -> {
                    Produto p = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(p, "id", 1L);
                    return p;
                });

        ProdutoResponse resposta = service.criarProduto(
                auth,
                new ProdutoRequest(
                        "Camisa",
                        "CAM001",
                        "Camisa de algodao",
                        10
                )
        );

        assertEquals("Camisa", resposta.nome());
        assertEquals("CAM001", resposta.sku());
        assertEquals(10, resposta.estoqueMinimo());
    }

    @Test
    void deveBloquearProdutoDuplicado() {

        when(produtos.existsByProprietarioIdAndSku(
                1L, "CAM001"))
                .thenReturn(true);

        assertThrows(BusinessException.class, () ->
                service.criarProduto(
                        auth,
                        new ProdutoRequest(
                                "Camisa",
                                "CAM001",
                                null,
                                10
                        )
                )
        );

        verify(produtos, never())
                .saveAndFlush(any(Produto.class));
    }

    @Test
    void deveCriarLoteComQRCodeEEntradaInicial() {

        when(produtos.findByIdAndProprietarioId(1L, 1L))
                .thenReturn(Optional.of(produto));

        when(users.getReferenceById(1L))
                .thenReturn(usuario);

        when(lotes.saveAndFlush(any(LoteEstoque.class)))
                .thenAnswer(invocacao -> {
                    LoteEstoque l = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(l, "id", 2L);
                    return l;
                });

        when(qrCodes.save(any(QRCode.class)))
                .thenAnswer(invocacao ->
                        invocacao.getArgument(0));

        LoteResponse resposta = service.criarLote(
                auth,
                new LoteRequest(1L, "LOTE002", 50)
        );

        assertEquals(50, resposta.quantidade());
        assertNotNull(resposta.qrCode());
        assertFalse(resposta.qrCode().isBlank());

        verify(qrCodes).save(any(QRCode.class));

        verify(movimentacoes).save(argThat(m ->
                m.getTipo() == Movimentacao.Tipo.ENTRADA
                        && m.getQuantidade() == 50));
    }

    @Test
    void deveRegistrarEntradaDeEstoque() {

        when(lotes.buscarParaMovimentacao(1L, 1L))
                .thenReturn(Optional.of(lote));

        when(users.getReferenceById(1L))
                .thenReturn(usuario);

        when(movimentacoes.save(any(Movimentacao.class)))
                .thenAnswer(invocacao ->
                        invocacao.getArgument(0));

        MovimentacaoResponse resposta = service.movimentar(
                auth,
                1L,
                new MovimentacaoRequest(
                        Movimentacao.Tipo.ENTRADA,
                        30,
                        "Reposicao"
                )
        );

        assertEquals(130, lote.getQuantidade());
        assertEquals(30, resposta.quantidade());
        assertEquals(
                Movimentacao.Tipo.ENTRADA,
                resposta.tipo()
        );

        verify(movimentacoes).save(any(Movimentacao.class));
    }

    @Test
    void deveRegistrarSaidaDeEstoque() {

        when(lotes.buscarParaMovimentacao(1L, 1L))
                .thenReturn(Optional.of(lote));

        when(users.getReferenceById(1L))
                .thenReturn(usuario);

        when(movimentacoes.save(any(Movimentacao.class)))
                .thenAnswer(invocacao ->
                        invocacao.getArgument(0));

        MovimentacaoResponse resposta = service.movimentar(
                auth,
                1L,
                new MovimentacaoRequest(
                        Movimentacao.Tipo.SAIDA,
                        40,
                        "Venda"
                )
        );

        assertEquals(60, lote.getQuantidade());
        assertEquals(
                Movimentacao.Tipo.SAIDA,
                resposta.tipo()
        );

        verify(movimentacoes).save(any(Movimentacao.class));
    }

    @Test
    void deveBloquearSaidaComEstoqueInsuficiente() {

        when(lotes.buscarParaMovimentacao(1L, 1L))
                .thenReturn(Optional.of(lote));

        assertThrows(BusinessException.class, () ->
                service.movimentar(
                        auth,
                        1L,
                        new MovimentacaoRequest(
                                Movimentacao.Tipo.SAIDA,
                                150,
                                null
                        )
                )
        );

        assertEquals(100, lote.getQuantidade());

        verifyNoInteractions(movimentacoes);
    }

    @Test
    void deveBloquearQuantidadeInvalida() {

        when(lotes.buscarParaMovimentacao(1L, 1L))
                .thenReturn(Optional.of(lote));

        assertThrows(BusinessException.class, () ->
                service.movimentar(
                        auth,
                        1L,
                        new MovimentacaoRequest(
                                Movimentacao.Tipo.ENTRADA,
                                0,
                                null
                        )
                )
        );

        assertEquals(100, lote.getQuantidade());

        verifyNoInteractions(movimentacoes);
    }

    @Test
    void deveBloquearAcessoAoLoteDeOutroUsuario() {

        AuthUser outroUsuario = new AuthUser(
                2L,
                Role.CONFECCAO,
                "Outro Usuario"
        );

        when(lotes.findByIdAndProdutoProprietarioId(1L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () ->
                service.buscarLote(outroUsuario, 1L)
        );

        verifyNoInteractions(qrCodes);
    }

    @Test
    void deveBloquearMovimentacaoDeOutroUsuario() {

        AuthUser outroUsuario = new AuthUser(
                2L,
                Role.CONFECCAO,
                "Outro Usuario"
        );

        when(lotes.buscarParaMovimentacao(1L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () ->
                service.movimentar(
                        outroUsuario,
                        1L,
                        new MovimentacaoRequest(
                                Movimentacao.Tipo.SAIDA,
                                10,
                                null
                        )
                )
        );

        assertEquals(100, lote.getQuantidade());

        verifyNoInteractions(movimentacoes);
    }

    @Test
    void deveBuscarLotePorQRCode() {

        QRCode qr = new QRCode(lote);

        when(qrCodes.findByCodigoAndLoteProdutoProprietarioId(
                qr.getCodigo(), 1L))
                .thenReturn(Optional.of(qr));

        LoteResponse resposta = service.buscarPorQRCode(
                auth,
                qr.getCodigo()
        );

        assertEquals("LOTE001", resposta.codigo());
        assertEquals(100, resposta.quantidade());
        assertEquals(qr.getCodigo(), resposta.qrCode());
    }

    @Test
    void deveCalcularDashboard() {

        when(produtos.findByProprietarioId(1L))
                .thenReturn(List.of(produto));

        when(lotes.findByProdutoProprietarioId(1L))
                .thenReturn(List.of(lote));

        DashboardResponse resposta = service.dashboard(auth);

        assertEquals(1, resposta.totalProdutos());
        assertEquals(1, resposta.totalLotes());
        assertEquals(100, resposta.totalUnidades());
        assertEquals(0, resposta.produtosEstoqueBaixo());
    }

    @Test
    void deveIdentificarEstoqueBaixo() {

        lote.removerQuantidade(95);

        when(produtos.findByProprietarioId(1L))
                .thenReturn(List.of(produto));

        when(lotes.findByProdutoProprietarioId(1L))
                .thenReturn(List.of(lote));

        DashboardResponse resposta = service.dashboard(auth);

        assertEquals(5, resposta.totalUnidades());
        assertEquals(1, resposta.produtosEstoqueBaixo());
    }
}
