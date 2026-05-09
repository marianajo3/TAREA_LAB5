package com.example.l5_20233564.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
@Data
@AllArgsConstructor
@NoArgsConstructor
public class InvoiceFormDto {

    @NotBlank(message = "Debe seleccionar el tipo de comprobante")
    private String type;

    @NotNull(message = "Debe seleccionar un cliente")
    private Integer customerId;

    @NotNull(message = "La fecha es obligatoria")
    private LocalDate date;

    @Valid
    private List<InvoiceDetailDto> details = new ArrayList<>();

}