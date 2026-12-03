package com.vnfontes.produtos.config;

import com.vnfontes.produtos.model.Produto;
import com.vnfontes.produtos.repository.ProdutoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Configuration
public class DataSeeder {

    private static final String[] CATEGORIAS = {"eletronicos", "livros", "moda", "casa", "esporte"};
    private static final String[] BASES = {"Fone", "Romance", "Camiseta", "Luminária", "Bola"};

    @Bean
    CommandLineRunner seed(ProdutoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            Random random = new Random(42);
            List<Produto> produtos = new ArrayList<>();
            for (int i = 1; i <= 150; i++) {
                int c = i % CATEGORIAS.length;
                BigDecimal preco = BigDecimal.valueOf(10 + random.nextDouble() * 1990)
                        .setScale(2, RoundingMode.HALF_UP);
                boolean ativo = random.nextInt(100) < 80;
                produtos.add(new Produto(BASES[c] + " " + i, CATEGORIAS[c], preco, ativo));
            }
            repository.saveAll(produtos);
        };
    }
}
