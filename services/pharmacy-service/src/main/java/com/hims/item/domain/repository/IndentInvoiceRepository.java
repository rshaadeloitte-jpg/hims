package com.hims.item.domain.repository;

import com.hims.item.domain.model.IndentInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface IndentInvoiceRepository extends JpaRepository<IndentInvoice, Long> {
    List<IndentInvoice> findByIndentIdOrderByInvoiceIdDesc(Long indentId);
    List<IndentInvoice> findAllByOrderByInvoiceIdDesc();

    @Query(value = "SELECT nextval('ihms_item.t_indent_invoice_seq')", nativeQuery = true)
    long nextId();
}
