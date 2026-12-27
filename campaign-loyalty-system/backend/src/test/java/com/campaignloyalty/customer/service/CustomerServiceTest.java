package com.campaignloyalty.customer.service;

import com.campaignloyalty.customer.entity.Customer;
import com.campaignloyalty.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void registersAndNormalizesNamePhoneAndDeviceBinding() {
        when(customerRepository.findByDeviceId("device-1")).thenReturn(null);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(1);
            }
            return saved;
        });
        when(customerRepository.findByPhoneNumber("0911 223 344")).thenReturn(null);
        when(customerRepository.findByPhoneNumber("0911223344")).thenReturn(null);

        Customer customer = customerService.registerLoyalCustomer(
                "device-1",
                "  Abebe   Kebede  ",
                " 0911 223 344 ",
                null);

        assertEquals("device-1", customer.getDeviceId());
        assertEquals("Abebe Kebede", customer.getFullName());
        assertEquals("0911223344", customer.getPhoneNumber());
    }

    @Test
    void rejectsLinkDeviceWhenPhoneIsAlreadyBoundToAnotherDevice() {
        Customer existing = new Customer();
        existing.setId(5);
        existing.setDeviceId("device-original");
        existing.setFullName("Abebe Kebede");
        existing.setPhoneNumber("0911223344");
        existing.setRegisteredAt(LocalDateTime.now().minusDays(2));

        when(customerRepository.findByPhoneNumber("0911223344")).thenReturn(existing);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> customerService.linkDeviceByPhone("device-new", "0911223344"));

        assertEquals("This phone number is already registered to a different device.", error.getMessage());
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void matchesPhoneAndNameWithNormalizationAndRejectsMismatches() {
        Customer customer = new Customer();
        customer.setId(1);
        customer.setDeviceId("device-1");
        customer.setFullName("Abebe Kebede");
        customer.setPhoneNumber("0911 223 344");
        customer.setRegisteredAt(LocalDateTime.now());

        assertTrue(customerService.matchesPhoneNumber(customer, "0911223344"));
        assertTrue(customerService.matchesPhoneNumber(customer, "0911-223-344"));
        assertFalse(customerService.matchesPhoneNumber(customer, "0922334455"));

        assertTrue(customerService.matchesFullName(customer, "  abebe   KEBEDE "));
        assertFalse(customerService.matchesFullName(customer, "Other Name"));
    }
}
