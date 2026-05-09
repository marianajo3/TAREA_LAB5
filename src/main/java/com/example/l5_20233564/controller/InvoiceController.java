package com.example.l5_20233564.controller;

import com.example.l5_20233564.dto.InvoiceDetailDto;
import com.example.l5_20233564.dto.InvoiceFormDto;
import com.example.l5_20233564.entity.Customer;
import com.example.l5_20233564.entity.Invoice;
import com.example.l5_20233564.entity.Product;
import com.example.l5_20233564.entity.InvoiceDetail;

import com.example.l5_20233564.repository.CustomerRepository;
import com.example.l5_20233564.repository.InvoiceDetailRepository;
import com.example.l5_20233564.repository.InvoiceRepository;
import com.example.l5_20233564.repository.ProductRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.*;

        import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Controller
public class InvoiceController {
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private InvoiceRepository invoiceRepository;
    @Autowired
    private InvoiceDetailRepository invoiceDetailRepository;

    @GetMapping("/invoices/lista")
    public String listarInvoices(Model model) {

        model.addAttribute("invoices", invoiceRepository.findAll());

        return "invoices/lista";
    }

    @GetMapping("/invoices/nuevo")
    public String nuevoInvoice(Model model) {

        InvoiceFormDto form = new InvoiceFormDto();
        form.getDetails().add(new InvoiceDetailDto());

        model.addAttribute("invoiceForm", form);
        model.addAttribute("customers", customerRepository.findAll());
        model.addAttribute("products", productRepository.findAll());

        return "invoices/formulario";
    }

    @PostMapping("/invoices/guardar")
    public String guardarInvoices(
            @Valid @ModelAttribute("invoiceForm") InvoiceFormDto form,
            BindingResult bindingResult,
            Model model
    ) {

        if (form.getDate() != null &&
                form.getDate().isAfter(LocalDate.now())) {

            bindingResult.rejectValue(
                    "date",
                    "future",
                    "La fecha no puede ser futura"
            );
        }

        Customer customer = null;

        if (form.getCustomerId() != null) {

            customer = customerRepository
                    .findById(form.getCustomerId())
                    .orElse(null);
        }

        if (customer != null && form.getType() != null) {

            if (form.getType().equals("FACTURA") &&
                    !customer.getDocument_type().equals("RUC")) {

                bindingResult.rejectValue(
                        "type",
                        "invalid",
                        "Factura solo permite clientes con RUC"
                );
            }

            if (form.getType().equals("BOLETA") &&
                    !customer.getDocument_type().equals("DNI")) {

                bindingResult.rejectValue(
                        "type",
                        "invalid",
                        "Boleta solo permite clientes con DNI"
                );
            }
        }

        if (form.getDetails() == null ||
                form.getDetails().isEmpty()) {

            bindingResult.reject(
                    "details",
                    "Debe agregar al menos un producto"
            );
        }

        Set<Integer> usedProducts = new HashSet<>();

        double total = 0;

        for (InvoiceDetailDto dto : form.getDetails()) {

            if (!usedProducts.add(dto.getProductId())) {

                bindingResult.reject(
                        "duplicate",
                        "No se puede repetir el mismo producto"
                );
            }

            Product product = productRepository
                    .findById(dto.getProductId())
                    .orElse(null);

            if (product == null) {
                continue;
            }

            if (dto.getQuantity() > product.getStock()) {

                bindingResult.reject(
                        "stock",
                        "Stock insuficiente para: "
                                + product.getName()
                );
            }

            double subtotal =
                    dto.getQuantity() * product.getPrice();

            total += subtotal;
        }

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "customers",
                    customerRepository.findAll()
            );

            model.addAttribute(
                    "products",
                    productRepository.findAll()
            );

            return "invoices/formulario";
        }

        Invoice invoice = new Invoice();

        invoice.setType(form.getType());
        invoice.setDate(form.getDate());
        invoice.setCustomer(customer);
        invoice.setTotal(total);

        invoiceRepository.save(invoice);

        for (InvoiceDetailDto dto : form.getDetails()) {

            Product product = productRepository
                    .findById(dto.getProductId())
                    .orElse(null);

            if (product == null) {
                continue;
            }

            double subtotal =
                    dto.getQuantity() * product.getPrice();

            InvoiceDetail detail = new InvoiceDetail();

            detail.setInvoice(invoice);
            detail.setProduct(product);
            detail.setQuantity(dto.getQuantity());
            detail.setPrice(product.getPrice());
            detail.setSubtotal(subtotal);

            invoiceDetailRepository.save(detail);

            product.setStock(
                    product.getStock() - dto.getQuantity()
            );

            productRepository.save(product);
        }

        return "redirect:/invoices/lista";
    }
}
