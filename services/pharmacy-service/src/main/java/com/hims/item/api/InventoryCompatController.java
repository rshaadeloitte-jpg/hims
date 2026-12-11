package com.hims.item.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.item.application.IndentService;
import com.hims.item.application.ItemEnquiryService;
import com.hims.item.application.ItemEnquiryView;
import com.hims.item.application.StockService;
import com.hims.item.application.exceptions.InvalidItemRequestException;
import com.hims.item.application.exceptions.ItemNotFoundException;
import com.hims.item.domain.model.Indent;
import com.hims.item.domain.model.IndentInvoice;
import com.hims.item.domain.model.ItemStockBalance;
import com.hims.item.domain.repository.IndentInvoiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * M13/M14 Inventory & Procurement route compatibility + Indent Invoice API:
 * bridges frontend /api/v1/inventory/{indents,adjustments,items/enquiry,stock-trend,indent-invoices}.
 */
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryCompatController {

    private final IndentService indentService;
    private final StockService stockService;
    private final ItemEnquiryService enquiryService;
    private final IndentInvoiceRepository invoiceRepo;
    private final JdbcTemplate jdbc;

    public InventoryCompatController(
            IndentService indentService,
            StockService stockService,
            ItemEnquiryService enquiryService,
            IndentInvoiceRepository invoiceRepo,
            JdbcTemplate jdbc) {
        this.indentService = indentService;
        this.stockService = stockService;
        this.enquiryService = enquiryService;
        this.invoiceRepo = invoiceRepo;
        this.jdbc = jdbc;
    }

    @GetMapping("/indents")
    public List<Indent> listIndents(@RequestParam(required = false) Short status) {
        return indentService.list(status);
    }

    @PostMapping("/indents")
    public ResponseEntity<Indent> createIndent(@RequestBody(required = false) JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indentService.create(body));
    }

    @GetMapping("/adjustments")
    public List<Map<String, Object>> listAdjustments(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) Long itemId) {
        if (storeId != null && itemId != null) {
            return jdbc.queryForList("""
                    SELECT id, store_id, item_id, batch_id, operation, quantity, balance_after, remarks, added_datetime
                    FROM ihms_item.item_stock_ledger
                    WHERE movement_type = 8 AND store_id = ? AND item_id = ?
                    ORDER BY id DESC LIMIT 200
                    """, storeId, itemId);
        }
        return jdbc.queryForList("""
                SELECT id, store_id, item_id, batch_id, operation, quantity, balance_after, remarks, added_datetime
                FROM ihms_item.item_stock_ledger
                WHERE movement_type = 8
                ORDER BY id DESC LIMIT 200
                """);
    }

    @PostMapping("/adjustments")
    public ItemStockBalance createAdjustment(@RequestBody(required = false) JsonNode body) {
        Long storeId = body == null || body.path("storeId").asLong(0) == 0 ? null : body.path("storeId").asLong();
        Long itemId = body == null || body.path("itemId").asLong(0) == 0 ? null : body.path("itemId").asLong();
        Long batchId = body == null || body.path("batchId").isMissingNode() || body.path("batchId").isNull() ? null : body.path("batchId").asLong();
        BigDecimal qty = body == null || body.path("quantity").isMissingNode() ? null : body.path("quantity").decimalValue();
        Short op = body == null || body.path("operation").isMissingNode() ? 1 : body.path("operation").shortValue();
        String reason = body == null ? null : body.path("reason").asText(body.path("remarks").asText(null));
        return stockService.adjustStock(storeId, itemId, batchId, qty, op, reason);
    }

    @GetMapping("/items/enquiry")
    public List<ItemEnquiryView.SearchRow> itemEnquiry(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false, defaultValue = "true") boolean includeZeroStock,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "50") int size) {
        String q = (name != null && !name.isBlank()) ? name : search;
        return enquiryService.search(q, storeId, includeZeroStock, page, size);
    }

    @GetMapping("/stock-trend")
    public List<Map<String, Object>> stockTrend(
            @RequestParam long itemId,
            @RequestParam(defaultValue = "30") int days) {
        int safeDays = Math.max(1, Math.min(days, 365));
        LocalDate from = LocalDate.now().minusDays(safeDays);
        return jdbc.queryForList("""
                SELECT DATE(added_datetime)::text AS date,
                       SUM(CASE WHEN operation = 1 THEN quantity ELSE 0 END) AS qty_in,
                       SUM(CASE WHEN operation = 2 THEN quantity ELSE 0 END) AS qty_out,
                       MAX(balance_after) AS closing_balance
                FROM ihms_item.item_stock_ledger
                WHERE item_id = ? AND added_datetime >= ?
                GROUP BY DATE(added_datetime)
                ORDER BY DATE(added_datetime) ASC
                """, itemId, Date.valueOf(from));
    }

    // ---- M14 Indent Invoices ------------------------------------------------

    @GetMapping("/indent-invoices")
    public List<IndentInvoice> listIndentInvoices(@RequestParam(required = false) Long indentId) {
        return indentId != null
                ? invoiceRepo.findByIndentIdOrderByInvoiceIdDesc(indentId)
                : invoiceRepo.findAllByOrderByInvoiceIdDesc();
    }

    @PostMapping("/indent-invoices")
    public ResponseEntity<IndentInvoice> createIndentInvoice(@RequestBody JsonNode body) {
        if (body == null || body.path("indentId").asLong(0) <= 0 || body.path("storeId").asLong(0) <= 0) {
            throw new InvalidItemRequestException("BEXA003", "indentId and storeId are required");
        }
        long id = invoiceRepo.nextId();
        IndentInvoice inv = new IndentInvoice();
        inv.setInvoiceId(id);
        inv.setIndentId(body.path("indentId").asLong());
        inv.setStoreId(body.path("storeId").asLong());
        if (body.hasNonNull("supplierId")) inv.setSupplierId(body.path("supplierId").asLong());
        String invNo = body.path("invoiceNo").asText("");
        inv.setInvoiceNo(invNo.isBlank() ? "IND-INV-" + String.format("%06d", id) : invNo.trim());
        inv.setInvoiceDate(Date.valueOf(LocalDate.now()));
        BigDecimal total = body.hasNonNull("totalAmount") ? body.path("totalAmount").decimalValue() : BigDecimal.ZERO;
        BigDecimal tax = body.hasNonNull("taxAmount") ? body.path("taxAmount").decimalValue() : BigDecimal.ZERO;
        inv.setTotalAmount(total);
        inv.setTaxAmount(tax);
        inv.setNetAmount(total.add(tax));
        inv.setDocStatus("DRAFT");
        inv.setRemarks(body.path("remarks").asText(null));
        Timestamp ts = Timestamp.from(Instant.now());
        inv.setAddedBy(1L); inv.setAddedDatetime(ts);
        inv.setUpdatedBy(1L); inv.setUpdatedDatetime(ts);
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceRepo.save(inv));
    }

    @PostMapping("/indent-invoices/{id}/post")
    public IndentInvoice postIndentInvoice(@PathVariable long id) {
        IndentInvoice inv = invoiceRepo.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("NOT_FOUND", "Indent invoice not found: " + id));
        inv.setDocStatus("POSTED");
        inv.setUpdatedDatetime(Timestamp.from(Instant.now()));
        return invoiceRepo.save(inv);
    }
}
