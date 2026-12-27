package id.ac.ui.cs.advprog.kebun.service;

import id.ac.ui.cs.advprog.kebun.dto.SupirResponse;
import id.ac.ui.cs.advprog.kebun.exception.ConflictException;
import id.ac.ui.cs.advprog.kebun.exception.NotFoundException;
import id.ac.ui.cs.advprog.kebun.integration.AuthClient;
import id.ac.ui.cs.advprog.kebun.integration.MandorAssignedEvent;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import id.ac.ui.cs.advprog.kebun.model.Kebun.Point;
import id.ac.ui.cs.advprog.kebun.repository.KebunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KebunServiceTest {

    private final KebunRepository repository = mock(KebunRepository.class);
    private final AuthClient authClient = mock(AuthClient.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final KebunService service = new KebunService(repository, authClient, events);

    private final Kebun kebunA = kebun("A", 0);
    private final Kebun kebunB = kebun("B", 100);

    @BeforeEach
    void setUp() {
        when(repository.findByCode("A")).thenReturn(Optional.of(kebunA));
        when(repository.findByCode("B")).thenReturn(Optional.of(kebunB));
        when(authClient.requireMandor("7")).thenReturn("7");
        when(authClient.requireSupir("9")).thenReturn("9");
    }

    @Test
    void createLocksBeforeCheckingForOverlap() {
        Kebun kebunC = kebun("C", 200);
        when(repository.findAllExcept("C")).thenReturn(List.of(kebunA, kebunB));

        service.create(kebunC);

        InOrder order = inOrder(repository);
        order.verify(repository).lockForWrite();
        order.verify(repository).findAllExcept("C");
        order.verify(repository).insert(kebunC);
    }

    @Test
    void createRejectsUsedCode() {
        assertThrows(ConflictException.class, () -> service.create(kebun("A", 500)));
        verify(repository, never()).insert(any());
    }

    @Test
    void createRejectsOverlap() {
        when(repository.findAllExcept("C")).thenReturn(List.of(kebunA));

        ConflictException e = assertThrows(ConflictException.class, () -> service.create(kebun("C", 5)));

        assertEquals("Kebun coordinates overlap with kebun A", e.getMessage());
        verify(repository, never()).insert(any());
    }

    @Test
    void updateCannotChangeCode() {
        assertThrows(IllegalArgumentException.class, () -> service.update("A", kebun("Z", 0)));
        verify(repository, never()).update(any());
    }

    @Test
    void updateRejectsOverlapWithAnotherKebun() {
        when(repository.findAllExcept("A")).thenReturn(List.of(kebunB));

        assertThrows(ConflictException.class, () -> service.update("A", kebun("A", 95)));
        verify(repository, never()).update(any());
    }

    @Test
    void deleteFailsWhileMandorIsAssigned() {
        when(repository.findMandorId("A")).thenReturn(Optional.of("7"));

        assertThrows(ConflictException.class, () -> service.delete("A"));
        verify(repository, never()).delete("A");
    }

    @Test
    void deleteFailsForUnknownKebun() {
        assertThrows(NotFoundException.class, () -> service.delete("X"));
    }

    @Test
    void assignMandorPublishesEvent() {
        service.assignMandor("A", "7");

        verify(repository).assignMandor("A", "7");
        verify(events).publishEvent(new MandorAssignedEvent("A", "7"));
    }

    @Test
    void reassignMandorMovesToTheNewKebun() {
        when(repository.findMandorId("A")).thenReturn(Optional.of("7"));

        service.reassignMandor("A", "7", "B");

        verify(repository).assignMandor("B", "7");
        verify(events).publishEvent(new MandorAssignedEvent("B", "7"));
    }

    @Test
    void reassignNeedsAValidDestination() {
        when(repository.findMandorId("A")).thenReturn(Optional.of("7"));
        when(repository.findSupirIds("A")).thenReturn(List.of("9"));

        assertThrows(IllegalArgumentException.class, () -> service.reassignMandor("A", "7", " "));
        assertThrows(IllegalArgumentException.class, () -> service.reassignMandor("A", "7", "A"));
        assertThrows(NotFoundException.class, () -> service.reassignMandor("A", "7", "X"));
        assertThrows(IllegalArgumentException.class, () -> service.reassignSupir("A", "9", null));

        verify(repository, never()).assignMandor(any(), any());
        verify(repository, never()).assignSupir(any(), any());
    }

    @Test
    void reassignFailsWhenNotAssignedToTheSourceKebun() {
        when(repository.findMandorId("A")).thenReturn(Optional.of("8"));

        assertThrows(IllegalArgumentException.class, () -> service.reassignMandor("A", "7", "B"));
        assertThrows(IllegalArgumentException.class, () -> service.reassignSupir("A", "9", "B"));
    }

    @Test
    void reassignSupirMovesToTheNewKebun() {
        when(repository.findSupirIds("A")).thenReturn(List.of("9", "10"));

        service.reassignSupir("A", "9", "B");

        verify(repository).assignSupir("B", "9");
    }

    @Test
    void findSupirFiltersByNameAndSkipsDeletedUsers() {
        when(repository.findSupirIds("A")).thenReturn(List.of("9", "10", "11"));
        when(authClient.findUser("9")).thenReturn(Optional.of(new AuthClient.User(9L, "Budi Santoso", "SUPIR")));
        when(authClient.findUser("10")).thenReturn(Optional.of(new AuthClient.User(10L, "Agus", "SUPIR")));
        when(authClient.findUser("11")).thenReturn(Optional.empty());

        assertEquals(List.of(new SupirResponse("9", "Budi Santoso")), service.findSupir("A", "budi"));
    }

    private static Kebun kebun(String code, double x) {
        return new Kebun("Kebun " + code, code, 1,
                List.of(new Point(x, 0), new Point(x + 10, 0), new Point(x + 10, 10), new Point(x, 10)));
    }
}
