package com.acme.ems.dto.response;

import java.util.List;

/** @param total how many match in all, across every page */
public record PageResponse<T>(List<T> items, long total, int page, int size) {
}
