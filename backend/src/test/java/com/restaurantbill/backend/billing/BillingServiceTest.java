package com.restaurantbill.backend.billing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillingServiceTest {
    @Test
    void createBillCalculatesTotalsAndStoresItems() {
        BillRepository billRepository = mock(BillRepository.class);
        InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
        when(billRepository.save(any(Bill.class))).thenAnswer(invocation -> {
            Bill bill = invocation.getArgument(0);
            bill.setId(1L);
            return bill;
        });

        BillingService billingService = new BillingService(billRepository, invoiceRepository);
        BillingService.CreateBillRequest request = new BillingService.CreateBillRequest(
                "Ada Lovelace",
                "Table 12",
                "Signature Pasta",
                2,
                new BigDecimal("12.50")
        );

        Bill bill = billingService.createBill(request);

        assertThat(bill.getCustomerName()).isEqualTo("Ada Lovelace");
        assertThat(bill.getItems()).hasSize(1);
        assertThat(bill.getSubtotal()).isEqualByComparingTo("25.00");
        assertThat(bill.getTotalAmount()).isEqualByComparingTo("27.50");
        assertThat(bill.getStatus()).isEqualTo("OPEN");
    }
}
