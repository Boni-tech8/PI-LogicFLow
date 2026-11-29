
package com.logicflow.estoque;

import com.logicflow.estoque.EstoqueDtos.*;
import com.logicflow.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/estoque")
@PreAuthorize("hasAnyRole('CONFECCAO', 'FACCAO')")
public class EstoqueController {

    private final EstoqueService service;
    private final QRCodeService qrCodeService;

    public EstoqueController(
            EstoqueService service,
            QRCodeService qrCodeService) {

        this.service = service;
        this.qrCodeService = qrCodeService;
    }

    @PostMapping("/produtos")
    public ResponseEntity<ProdutoResponse> criarProduto(
            @AuthenticationPrincipal AuthUser auth,
            @Valid @RequestBody ProdutoRequest body) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.criarProduto(auth, body));
    }

    @GetMapping("/produtos")
    public List<ProdutoResponse> listarProdutos(
            @AuthenticationPrincipal AuthUser auth) {

        return service.listarProdutos(auth);
    }

    @PostMapping("/lotes")
    public ResponseEntity<LoteResponse> criarLote(
            @AuthenticationPrincipal AuthUser auth,
            @Valid @RequestBody LoteRequest body) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.criarLote(auth, body));
    }

    @GetMapping("/lotes")
    public List<LoteResponse> listarLotes(
            @AuthenticationPrincipal AuthUser auth) {

        return service.listarLotes(auth);
    }

    @GetMapping("/lotes/{id}")
    public LoteResponse buscarLote(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable Long id) {

        return service.buscarLote(auth, id);
    }

    @PostMapping("/lotes/{id}/movimentacoes")
    public ResponseEntity<MovimentacaoResponse> movimentar(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable Long id,
            @Valid @RequestBody MovimentacaoRequest body) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.movimentar(auth, id, body));
    }

    @GetMapping("/lotes/{id}/movimentacoes")
    public List<MovimentacaoResponse> listarMovimentacoes(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable Long id) {

        return service.listarMovimentacoes(auth, id);
    }

    @GetMapping("/movimentacoes")
    public List<MovimentacaoResponse> listarTodasMovimentacoes(
            @AuthenticationPrincipal AuthUser auth) {

        return service.listarTodasMovimentacoes(auth);
    }

    @GetMapping("/lotes/{id}/qrcode")
    public QRCodeResponse obterQRCode(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable Long id) {

        return service.obterQRCode(auth, id);
    }

    @GetMapping(
            value = "/lotes/{id}/qrcode/imagem",
            produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> obterImagemQRCode(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable Long id) {

        QRCodeResponse qrCode = service.obterQRCode(auth, id);

        byte[] imagem = qrCodeService.gerarImagem(
                qrCode.codigo());

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(imagem);
    }

    @GetMapping("/qrcode/{codigo}")
    public LoteResponse buscarPorQRCode(
            @AuthenticationPrincipal AuthUser auth,
            @PathVariable String codigo) {

        return service.buscarPorQRCode(auth, codigo);
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(
            @AuthenticationPrincipal AuthUser auth) {

        return service.dashboard(auth);
    }
}
