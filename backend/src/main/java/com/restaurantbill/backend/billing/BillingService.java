package com.restaurantbill.backend.billing;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

@Service
public class BillingService {
    private final BillRepository billRepository;
    private final InvoiceRepository invoiceRepository;

    public BillingService(BillRepository billRepository, InvoiceRepository invoiceRepository) {
        this.billRepository = billRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public Bill createBill(CreateBillRequest request) {
        Bill bill = new Bill(request.customerName(), request.tableNumber());
        BillItem item = new BillItem(request.itemName(), request.quantity(), request.unitPrice());
        bill.addItem(item);
        bill.recalculateTotals();
        return billRepository.save(bill);
    }

    public Optional<Invoice> createInvoiceForBill(Long billId) {
        return billRepository.findById(billId).map(bill -> {
            Invoice invoice = new Invoice(bill, bill.getTotalAmount());
            return invoiceRepository.save(invoice);
        });
    }

    public Optional<Invoice> markInvoicePaid(Long invoiceId) {
        return invoiceRepository.findById(invoiceId).map(invoice -> {
            invoice.markPaid();
            return invoiceRepository.save(invoice);
        });
    }

    public Optional<byte[]> generateInvoiceReceipt(Long billId) {
        return billRepository.findById(billId).map(bill -> {
            Invoice invoice = invoiceRepository.findByBillId(billId)
                    .orElseGet(() -> invoiceRepository.save(new Invoice(bill, bill.getTotalAmount())));

            try (PDDocument document = new PDDocument();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                PDPage page = new PDPage();
                document.addPage(page);

                PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    contentStream.beginText();
                    contentStream.setFont(titleFont, 18);
                    contentStream.newLineAtOffset(50, 720);
                    contentStream.showText("Restaurant Bill Receipt");
                    contentStream.endText();

                    contentStream.beginText();
                    contentStream.setFont(bodyFont, 12);
                    contentStream.newLineAtOffset(50, 690);
                    contentStream.showText("Invoice ID: " + invoice.getId());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Bill ID: " + bill.getId());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Customer: " + bill.getCustomerName());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Table: " + bill.getTableNumber());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Created: " + bill.getCreatedAt());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Status: " + invoice.getStatus());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("----------------------------------------");
                    contentStream.newLineAtOffset(0, -18);

                    for (BillItem item : bill.getItems()) {
                        contentStream.showText(item.getDescription() + " x" + item.getQuantity() + " @ " + item.getUnitPrice() + " = " + item.getLineTotal());
                        contentStream.newLineAtOffset(0, -16);
                    }

                    contentStream.showText("----------------------------------------");
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Subtotal: " + bill.getSubtotal());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Service: " + bill.getServiceCharge());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Total: " + bill.getTotalAmount());
                    contentStream.endText();
                }

                document.save(outputStream);
                return outputStream.toByteArray();
            } catch (IOException e) {
                throw new RuntimeException("Unable to generate receipt PDF", e);
            }
        });
    }

    public record CreateBillRequest(String customerName, String tableNumber, String itemName, Integer quantity, BigDecimal unitPrice) {}
}
