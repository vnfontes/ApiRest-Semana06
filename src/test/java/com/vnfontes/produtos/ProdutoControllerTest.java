package com.vnfontes.produtos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProdutoControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void paginacaoBasicaRetornaFatiaEMetadados() throws Exception {
        mvc.perform(get("/produtos?page=2&limit=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(10)))
                .andExpect(jsonPath("$.meta.totalItems").value(150))
                .andExpect(jsonPath("$.meta.itemsPerPage").value(10))
                .andExpect(jsonPath("$.meta.currentPage").value(2))
                .andExpect(jsonPath("$.meta.totalPages").value(15))
                .andExpect(jsonPath("$.meta.links.prev", containsString("page=1")))
                .andExpect(jsonPath("$.meta.links.next", containsString("page=3")));
    }

    @Test
    void primeiraPaginaNaoTemPrevEUltimaNaoTemNext() throws Exception {
        mvc.perform(get("/produtos?page=1&limit=10"))
                .andExpect(jsonPath("$.meta.links.prev").value(nullValue()));
        mvc.perform(get("/produtos?page=15&limit=10"))
                .andExpect(jsonPath("$.meta.links.next").value(nullValue()));
    }

    @Test
    void limitAcimaDoMaximoEForcadoPara100() throws Exception {
        mvc.perform(get("/produtos?limit=9999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.itemsPerPage").value(100))
                .andExpect(jsonPath("$.data", hasSize(100)));
    }

    @Test
    void filtroPorCategoriaEAtivo() throws Exception {
        mvc.perform(get("/produtos?categoria=eletronicos&ativo=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.totalItems", greaterThan(0)))
                .andExpect(jsonPath("$.data[*].categoria", everyItem(is("eletronicos"))))
                .andExpect(jsonPath("$.data[*].ativo", everyItem(is(true))));
    }

    @Test
    void sortInvalidoRetorna400() throws Exception {
        mvc.perform(get("/produtos?sort=senha"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void faixaDePrecoInvertidaRetorna400() throws Exception {
        mvc.perform(get("/produtos?minPrice=500&maxPrice=100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tipoInvalidoRetorna400() throws Exception {
        mvc.perform(get("/produtos?minPrice=abc"))
                .andExpect(status().isBadRequest());
    }
}
