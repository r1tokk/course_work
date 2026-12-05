package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDocumentRequestDto {
    private String title;
    private Integer categoryId;
    private String properties;
    private List<Integer> tagIds;
    private List<DocumentBlockInputDto> blocks;
}
