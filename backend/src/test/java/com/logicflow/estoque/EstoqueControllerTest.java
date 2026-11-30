
package com.logicflow.estoque;

import com.logicflow.LogicflowApiApplication;
import com.logicflow.common.GlobalExceptionHandler;
import com.logicflow.config.SecurityConfig;
import com.logicflow.estoque.EstoqueDtos.*;
import com.logicflow.security.AuthUser;
import com.logicflow.security.JwtService;
import com.logicflow.user.Role;
import com.logicflow.user.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EstoqueController.class)
@ContextConfiguration(classes = LogicflowApiApplication.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
    "app.cors.origins=http://localhost:5173"
})
class EstoqueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EstoqueService estoqueService;

    @MockitoBean
    private QRCodeService qrCodeService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    private UsernamePasswordAuthenticationToken autenticar(Role perfil) {

        AuthUser usuario = new AuthUser(
                1L,
                perfil,
                "Usuario Teste"
        );

        return new UsernamePasswordAuthenticationToken(
                usuario,
                null,
                List.of(new SimpleGrantedAuthority(
                        "ROLE_" + perfil.name()))
        );
    }

    @Test
    void deveRetornar401SemAutenticacao() throws Exception {

        mockMvc.perform(get("/api/estoque/produtos"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveRetornar403ParaPerfilAdmin() throws Exception {

        mockMvc.perform(get("/api/estoque/produtos")
                .with(authentication(autenticar(Role.ADMIN))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(estoqueService);
    }

    @Test
    void devePermitirAcessoParaConfeccao() throws Exception {

        when(estoqueService.listarProdutos(any(AuthUser.class)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/estoque/produtos")
                .with(authentication(autenticar(Role.CONFECCAO))))
                .andExpect(status().isOk());
    }

    @Test
    void devePermitirAcessoParaFaccao() throws Exception {

        when(estoqueService.listarProdutos(any(AuthUser.class)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/estoque/produtos")
                .with(authentication(autenticar(Role.FACCAO))))
                .andExpect(status().isOk());
    }

    @Test
    void deveCriarProdutoComSucesso() throws Exception {

        ProdutoResponse resposta = new ProdutoResponse(
                1L,
                "Camisa",
                "CAM001",
                "Camisa de algodao",
                10,
                Instant.now()
        );

        when(estoqueService.criarProduto(
                any(AuthUser.class),
                any(ProdutoRequest.class)))
                .thenReturn(resposta);

        String json = """
                {
                    "nome": "Camisa",
                    "sku": "CAM001",
                    "descricao": "Camisa de algodao",
                    "estoqueMinimo": 10
                }
                """;

        mockMvc.perform(post("/api/estoque/produtos")
                .with(authentication(autenticar(Role.CONFECCAO)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Camisa"));
    }

    @Test
    void deveRejeitarProdutoInvalido() throws Exception {

        String json = """
                {
                    "nome": "",
                    "sku": "",
                    "estoqueMinimo": -1
                }
                """;

        mockMvc.perform(post("/api/estoque/produtos")
                .with(authentication(autenticar(Role.CONFECCAO)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveRetornarImagemQRCode() throws Exception {

        QRCodeResponse resposta = new QRCodeResponse(
                1L,
                "QR-TESTE-001",
                Instant.now()
        );

        byte[] imagem = new QRCodeService()
                .gerarImagem("QR-TESTE-001");

        when(estoqueService.obterQRCode(
                any(AuthUser.class), eq(1L)))
                .thenReturn(resposta);

        when(qrCodeService.gerarImagem("QR-TESTE-001"))
                .thenReturn(imagem);

        mockMvc.perform(get("/api/estoque/lotes/1/qrcode/imagem")
                .with(authentication(autenticar(Role.CONFECCAO))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(imagem));
    }

    @Test
    void deveCriarLoteComSucesso() throws Exception {

        LoteResponse resposta = new LoteResponse(
                1L, 1L, "Camisa", "LOTE-001", 100,
                "QR-LOTE-001", Instant.now()
        );

        when(estoqueService.criarLote(
                any(AuthUser.class),
                any(LoteRequest.class)))
                .thenReturn(resposta);

        String json = """
                {
                    "produtoId": 1,
                    "codigo": "LOTE-001",
                    "quantidadeInicial": 100
                }
                """;

        mockMvc.perform(post("/api/estoque/lotes")
                .with(authentication(autenticar(Role.CONFECCAO)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.produtoId").value(1))
                .andExpect(jsonPath("$.codigo").value("LOTE-001"))
                .andExpect(jsonPath("$.quantidade").value(100))
                .andExpect(jsonPath("$.qrCode").value("QR-LOTE-001"));

        org.mockito.Mockito.verify(estoqueService).criarLote(
                any(AuthUser.class),
                eq(new LoteRequest(1L, "LOTE-001", 100))
        );
    }

    @Test
    void deveRejeitarLoteInvalido() throws Exception {

        String json = """
                {
                    "produtoId": 0,
                    "codigo": "",
                    "quantidadeInicial": -10
                }
                """;

        mockMvc.perform(post("/api/estoque/lotes")
                .with(authentication(autenticar(Role.CONFECCAO)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveRetornar403AoCriarLoteComPerfilAdmin() throws Exception {

        String json = """
                {
                    "produtoId": 1,
                    "codigo": "LOTE-002",
                    "quantidadeInicial": 50
                }
                """;

        mockMvc.perform(post("/api/estoque/lotes")
                .with(authentication(autenticar(Role.ADMIN)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isForbidden());

        verifyNoInteractions(estoqueService);
    }

}
