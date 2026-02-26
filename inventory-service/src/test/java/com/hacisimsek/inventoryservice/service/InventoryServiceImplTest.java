package com.hacisimsek.inventoryservice.service;

import com.hacisimsek.inventory.model.InventoryItem;
import com.hacisimsek.inventory.model.InventoryReservation;
import com.hacisimsek.inventory.repository.InventoryRepository;
import com.hacisimsek.inventory.repository.ReservationRepository;
import com.hacisimsek.inventory.service.impl.InventoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    private UUID orderId;
    private UUID productId;
    private InventoryReservation reservation;
    private InventoryItem inventoryItem;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        productId = UUID.randomUUID();

        // Create a reservation item
        InventoryReservation.ReservationItem reservationItem = InventoryReservation.ReservationItem.builder()
                .productId(productId)
                .quantity(5)
                .build();

        // Create a reservation
        reservation = InventoryReservation.builder()
                .id(UUID.randomUUID())
                .orderId(orderId)
                .correlationId(UUID.randomUUID())
                .items(List.of(reservationItem))
                .status(InventoryReservation.ReservationStatus.CONFIRMED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // Create an inventory item
        inventoryItem = InventoryItem.builder()
                .id(productId)
                .name("Test Product")
                .description("Test Description")
                .availableQuantity(10)
                .reservedQuantity(5)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void cancelReservation_ShouldReturnInventoryAndCancelReservation() {
        // Arrange
        when(reservationRepository.findByOrderId(orderId)).thenReturn(Optional.of(reservation));
        when(inventoryRepository.findById(productId)).thenReturn(Optional.of(inventoryItem));
        when(inventoryRepository.save(any(InventoryItem.class))).thenReturn(inventoryItem);
        when(reservationRepository.save(any(InventoryReservation.class))).thenReturn(reservation);

        // Act
        inventoryService.cancelReservation(orderId);

        // Assert
        verify(reservationRepository, times(1)).findByOrderId(orderId);
        verify(inventoryRepository, times(1)).findById(productId);
        
        // Verify inventory quantities were updated correctly
        verify(inventoryRepository, times(1)).save(argThat(item -> 
            item.getAvailableQuantity() == 15 && // 10 + 5 returned
            item.getReservedQuantity() == 0      // 5 - 5 released
        ));
        
        // Verify reservation status was updated
        verify(reservationRepository, times(1)).save(argThat(res -> 
            res.getStatus() == InventoryReservation.ReservationStatus.CANCELLED
        ));
    }

    @Test
    void cancelReservation_WhenAlreadyCancelled_ShouldNotUpdateInventory() {
        // Arrange
        reservation.setStatus(InventoryReservation.ReservationStatus.CANCELLED);
        when(reservationRepository.findByOrderId(orderId)).thenReturn(Optional.of(reservation));

        // Act
        inventoryService.cancelReservation(orderId);

        // Assert
        verify(reservationRepository, times(1)).findByOrderId(orderId);
        verify(inventoryRepository, never()).findById(any());
        verify(inventoryRepository, never()).save(any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelReservation_WhenReservationNotFound_ShouldThrowException() {
        // Arrange
        when(reservationRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            inventoryService.cancelReservation(orderId);
        });

        assertTrue(exception.getMessage().contains("Reservation not found for order"));
        verify(reservationRepository, times(1)).findByOrderId(orderId);
        verify(inventoryRepository, never()).findById(any());
    }

    @Test
    void confirmReservation_ShouldUpdateReservationStatus() {
        // Arrange
        when(reservationRepository.findByOrderId(orderId)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(InventoryReservation.class))).thenReturn(reservation);

        // Act
        inventoryService.confirmReservation(orderId);

        // Assert
        verify(reservationRepository, times(1)).findByOrderId(orderId);
        verify(reservationRepository, times(1)).save(argThat(res -> 
            res.getStatus() == InventoryReservation.ReservationStatus.CONFIRMED
        ));
    }
}

// Made with Bob
