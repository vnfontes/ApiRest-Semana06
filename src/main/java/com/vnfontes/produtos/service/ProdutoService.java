package com.vnfontes.produtos.service;

import com.vnfontes.produtos.dto.PageResponse;
import com.vnfontes.produtos.exception.ParametroInvalidoException;
import com.vnfontes.produtos.model.Produto;
import com.vnfontes.produtos.repository.ProdutoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProdutoService {

    static final int LIMIT_PADRAO = 10;
    static final int LIMIT_MAXIMO = 100;
    private static final List<String> CAMPOS_ORDENAVEIS = List.of("id", "nome", "preco", "categoria");
    private static final String RECURSO = "/produtos";

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    public PageResponse<Produto> listar(int page, int limit, String sort, String order,
                                        String search, String categoria, Boolean ativo,
                                        BigDecimal minPrice, BigDecimal maxPrice) {

        // 1) Paginação: valores fora do intervalo são ajustados (nunca confiar no cliente)
        int paginaAtual = Math.max(page, 1);
        int itensPorPagina = limit < 1 ? LIMIT_PADRAO : Math.min(limit, LIMIT_MAXIMO);

        // 2) Ordenação: whitelist de campos, evita erro/abuso com campos arbitrários
        if (!CAMPOS_ORDENAVEIS.contains(sort)) {
            throw new ParametroInvalidoException(
                    "Parâmetro 'sort' inválido: '" + sort + "'. Valores aceitos: " + CAMPOS_ORDENAVEIS + ".");
        }
        Sort.Direction direcao;
        if ("asc".equalsIgnoreCase(order)) {
            direcao = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(order)) {
            direcao = Sort.Direction.DESC;
        } else {
            throw new ParametroInvalidoException("Parâmetro 'order' inválido: '" + order + "'. Use 'asc' ou 'desc'.");
        }

        // 3) Validação do intervalo de preço
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ParametroInvalidoException("'minPrice' não pode ser maior que 'maxPrice'.");
        }

        // Desempate por id: sem isso, itens com o mesmo valor podem "pular" ou repetir entre páginas
        Sort ordenacao = Sort.by(direcao, sort);
        if (!"id".equals(sort)) {
            ordenacao = ordenacao.and(Sort.by(Sort.Direction.ASC, "id"));
        }

        Pageable pageable = PageRequest.of(paginaAtual - 1, itensPorPagina, ordenacao); // Spring é 0-based
        Page<Produto> resultado = repository.findAll(montarFiltros(search, categoria, ativo, minPrice, maxPrice), pageable);

        // 4) Metadados + links HATEOAS (preservam filtros e ordenação)
        Map<String, Object> parametros = new LinkedHashMap<>();
        parametros.put("limit", itensPorPagina);
        parametros.put("sort", sort);
        parametros.put("order", direcao.name().toLowerCase());
        parametros.put("search", (search == null || search.isBlank()) ? null : search);
        parametros.put("categoria", categoria);
        parametros.put("ativo", ativo);
        parametros.put("minPrice", minPrice);
        parametros.put("maxPrice", maxPrice);

        int totalPaginas = resultado.getTotalPages();
        int ultima = Math.max(totalPaginas, 1);
        var links = new PageResponse.Links(
                link(parametros, 1),
                paginaAtual > 1 ? link(parametros, Math.min(paginaAtual - 1, ultima)) : null,
                paginaAtual < totalPaginas ? link(parametros, paginaAtual + 1) : null,
                link(parametros, ultima));

        var meta = new PageResponse.Meta(resultado.getTotalElements(), itensPorPagina,
                paginaAtual, totalPaginas, links);
        return new PageResponse<>(resultado.getContent(), meta);
    }

    private Specification<Produto> montarFiltros(String search, String categoria, Boolean ativo,
                                                 BigDecimal minPrice, BigDecimal maxPrice) {
        Specification<Produto> spec = (root, query, cb) -> cb.conjunction();

        if (search != null && !search.isBlank()) {
            String termo = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("nome")), termo));
        }
        if (categoria != null && !categoria.isBlank()) {
            String cat = categoria.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("categoria")), cat));
        }
        if (ativo != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ativo"), ativo));
        }
        if (minPrice != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("preco"), minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("preco"), maxPrice));
        }
        return spec;
    }

    private String link(Map<String, Object> parametros, int pagina) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(RECURSO).queryParam("page", pagina);
        parametros.forEach((nome, valor) -> {
            if (valor != null) {
                String texto = valor instanceof BigDecimal bd ? bd.toPlainString() : valor.toString();
                builder.queryParam(nome, texto);
            }
        });
        return builder.build().encode().toUriString();
    }
}
