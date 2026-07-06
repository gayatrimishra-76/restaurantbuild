package com.restaurantbill.backend.billing;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/billing")
public class BillingController {
    private final BillingService billingService;
    private final BillRepository billRepository;
    private final InvoiceRepository invoiceRepository;

    public BillingController(BillingService billingService, BillRepository billRepository, InvoiceRepository invoiceRepository) {
        this.billingService = billingService;
        this.billRepository = billRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @PostMapping("/bills")
    public ResponseEntity<?> createBill(@RequestBody BillingService.CreateBillRequest request) {
        return ResponseEntity.ok(BillResponse.from(billingService.createBill(request)));
    }

    @GetMapping("/bills")
    public ResponseEntity<List<BillResponse>> listBills() {
        return ResponseEntity.ok(billRepository.findAll().stream().map(BillResponse::from).toList());
    }

    @PostMapping("/bills/{billId}/invoice")
    public ResponseEntity<?> createInvoice(@PathVariable Long billId) {
        return billingService.createInvoiceForBill(billId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    public ResponseEntity<?> markInvoicePaid(@PathVariable Long invoiceId) {
        return billingService.markInvoicePaid(invoiceId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/bills/{billId}/receipt")
    public ResponseEntity<ByteArrayResource> downloadBillReceipt(@PathVariable Long billId) {
        return billingService.generateInvoiceReceipt(billId)
                .map(bytes -> {
                    ByteArrayResource resource = new ByteArrayResource(bytes);
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_PDF)
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-" + billId + ".pdf")
                            .body(resource);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/reports")
    public ResponseEntity<?> reports() {
        long totalBills = billRepository.count();
        long totalInvoices = invoiceRepository.count();
        return ResponseEntity.ok(Map.of(
                "totalBills", totalBills,
                "totalInvoices", totalInvoices,
                "status", "available"
        ));
    }

    public record BillResponse(
            Long id,
            String customerName,
            String tableNumber,
            String status,
            String subtotal,
            String serviceCharge,
            String totalAmount,
            String createdAt
    ) {
        static BillResponse from(Bill bill) {
            return new BillResponse(
                    bill.getId(),
                    bill.getCustomerName(),
                    bill.getTableNumber(),
                    bill.getStatus(),
                    bill.getSubtotal().toPlainString(),
                    bill.getServiceCharge().toPlainString(),
                    bill.getTotalAmount().toPlainString(),
                    bill.getCreatedAt().toString()
            );
        }
    }
}
