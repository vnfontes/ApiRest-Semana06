package com.vnfontes.produtos.dto;

import java.util.List;

public record PageResponse<T>(List<T> data, Meta meta) {

    public record Meta(long totalItems,
                       int itemsPerPage,
                       int currentPage,
                       int totalPages,
                       Links links) {
    }
    public record Links(String first, String prev, String next, String last) {
    }
}
