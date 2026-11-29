package com.logicflow.config;

import com.logicflow.user.Role;
import com.logicflow.user.User;
import com.logicflow.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@Profile("dev")
public class DemoSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    private final String senha;

    public DemoSeeder(
            UserRepository users,
            PasswordEncoder encoder,
            JdbcTemplate jdbc,
            @Value("${DEMO_PASSWORD:}") String senha) {
        this.users = users;
        this.encoder = encoder;
        this.jdbc = jdbc;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (senha.isBlank()) return;

        String telefone = "81999990062";

        if (users.existsByTelefone(telefone)) return;

        users.saveAndFlush(new User(
                "Confeccao Demonstracao",
                telefone,
                encoder.encode(senha),
                Role.CONFECCAO
        ));

        Long usuarioId = jdbc.queryForObject(
                "SELECT id FROM users WHERE telefone = ?",
                Long.class, telefone
        );

        String[] nomes = {
                "Camiseta de algodao",
                "Calca jeans",
                "Bermuda masculina",
                "Blusa feminina",
                "Uniforme escolar"
        };

        String[] skus = {
                "DEMO-CAM",
                "DEMO-CAL",
                "DEMO-BER",
                "DEMO-BLU",
                "DEMO-UNI"
        };

        int[][] quantidades = {
                {120, 80},
                {90, 60},
                {70, 50},
                {45, 35},
                {10, 5}
        };

        for (int i = 0; i < nomes.length; i++) {

            Long produtoId = jdbc.queryForObject(
                    "INSERT INTO produtos " +
                    "(proprietario_id, nome, sku, descricao, estoque_minimo) " +
                    "VALUES (?, ?, ?, ?, ?) RETURNING id",
                    Long.class,
                    usuarioId, nomes[i], skus[i],
                    "Produto de demonstracao do setor textil", 20
            );

            for (int j = 0; j < 2; j++) {

                String codigo = "DEMO-LOTE-" + (i + 1) + "-" + (j + 1);
                int quantidade = quantidades[i][j];

                Long loteId = jdbc.queryForObject(
                        "INSERT INTO lotes_estoque " +
                        "(produto_id, codigo, quantidade) " +
                        "VALUES (?, ?, ?) RETURNING id",
                        Long.class, produtoId, codigo, quantidade
                );

                jdbc.update(
                        "INSERT INTO qr_codes (lote_id, codigo) VALUES (?, ?)",
                        loteId, UUID.randomUUID().toString()
                );

                jdbc.update(
                        "INSERT INTO movimentacoes " +
                        "(lote_id, usuario_id, tipo, quantidade, observacao) " +
                        "VALUES (?, ?, ?, ?, ?)",
                        loteId, usuarioId, "ENTRADA",
                        quantidade, "Estoque inicial de demonstracao"
                );
            }
        }
    }
}
