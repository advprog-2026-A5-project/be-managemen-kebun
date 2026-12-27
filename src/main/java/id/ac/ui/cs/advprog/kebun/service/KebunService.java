package id.ac.ui.cs.advprog.kebun.service;

import id.ac.ui.cs.advprog.kebun.dto.KebunDetailResponse;
import id.ac.ui.cs.advprog.kebun.dto.SupirResponse;
import id.ac.ui.cs.advprog.kebun.exception.ConflictException;
import id.ac.ui.cs.advprog.kebun.exception.NotFoundException;
import id.ac.ui.cs.advprog.kebun.integration.AuthClient;
import id.ac.ui.cs.advprog.kebun.integration.MandorAssignedEvent;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import id.ac.ui.cs.advprog.kebun.repository.KebunRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class KebunService {

    private final KebunRepository kebunRepository;
    private final AuthClient authClient;
    private final ApplicationEventPublisher events;

    public KebunService(KebunRepository kebunRepository, AuthClient authClient, ApplicationEventPublisher events) {
        this.kebunRepository = kebunRepository;
        this.authClient = authClient;
        this.events = events;
    }

    // The lock has to come before the overlap check. Otherwise two requests can both see
    // an empty area and both insert. Keep the default isolation level here: with SERIALIZABLE
    // the snapshot is taken before the lock is granted, so the check would read old data.
    @Transactional
    public Kebun create(Kebun kebun) {
        kebunRepository.lockForWrite();
        if (kebunRepository.findByCode(kebun.code()).isPresent()) {
            throw new ConflictException("Kebun with code already exists: " + kebun.code());
        }
        rejectOverlap(kebun);
        kebunRepository.insert(kebun);
        return kebun;
    }

    @Transactional
    public Kebun update(String code, Kebun kebun) {
        if (!code.equals(kebun.code())) {
            throw new IllegalArgumentException("Kebun code is immutable and cannot be changed");
        }
        kebunRepository.lockForWrite();
        getByCode(code);
        rejectOverlap(kebun);
        kebunRepository.update(kebun);
        return kebun;
    }

    @Transactional
    public void delete(String code) {
        getByCode(code);
        if (kebunRepository.findMandorId(code).isPresent()) {
            throw new ConflictException("Cannot delete kebun with active mandor");
        }
        kebunRepository.delete(code);
    }

    public Kebun getByCode(String code) {
        return kebunRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Kebun not found with code: " + code));
    }

    public List<Kebun> search(String name, String code) {
        return kebunRepository.search(name.trim(), code.trim());
    }

    public KebunDetailResponse getDetail(String code) {
        Kebun kebun = getByCode(code);
        return new KebunDetailResponse(
                kebun.code(),
                kebun.name(),
                kebun.luas(),
                kebun.coordinates(),
                kebunRepository.findMandorId(code).orElse(null),
                kebunRepository.findSupirIds(code));
    }

    /** Names live in the auth service, so the name filter can't be done in SQL. */
    public List<SupirResponse> findSupir(String kebunCode, String name) {
        getByCode(kebunCode);
        String keyword = name.trim().toLowerCase();
        return kebunRepository.findSupirIds(kebunCode).stream()
                .map(authClient::findUser)
                .flatMap(Optional::stream)
                .filter(user -> user.nama() != null && user.nama().toLowerCase().contains(keyword))
                .map(user -> new SupirResponse(String.valueOf(user.id()), user.nama()))
                .toList();
    }

    public Optional<Kebun> findByMandor(Long mandorId) {
        return kebunRepository.findByMandorId(mandorId.toString());
    }

    public Optional<Kebun> findBySupir(Long supirId) {
        return kebunRepository.findBySupirId(supirId.toString());
    }

    @Transactional
    public void assignMandor(String kebunCode, String rawMandorId) {
        String mandorId = authClient.requireMandor(rawMandorId);
        getByCode(kebunCode);
        moveMandor(mandorId, kebunCode);
    }

    /** A mandor can't be removed without a new kebun, so unassigning is always a move. */
    @Transactional
    public void reassignMandor(String fromCode, String rawMandorId, String toCode) {
        String mandorId = authClient.requireMandor(rawMandorId);
        checkMove(fromCode, toCode);
        if (!kebunRepository.findMandorId(fromCode).equals(Optional.of(mandorId))) {
            throw new IllegalArgumentException("Mandor is not assigned to the source kebun");
        }
        moveMandor(mandorId, toCode);
    }

    @Transactional
    public void assignSupir(String kebunCode, String rawSupirId) {
        String supirId = authClient.requireSupir(rawSupirId);
        getByCode(kebunCode);
        kebunRepository.assignSupir(kebunCode, supirId);
    }

    @Transactional
    public void reassignSupir(String fromCode, String rawSupirId, String toCode) {
        String supirId = authClient.requireSupir(rawSupirId);
        checkMove(fromCode, toCode);
        if (!kebunRepository.findSupirIds(fromCode).contains(supirId)) {
            throw new IllegalArgumentException("Supir is not assigned to the source kebun");
        }
        kebunRepository.assignSupir(toCode, supirId);
    }

    private void moveMandor(String mandorId, String kebunCode) {
        kebunRepository.assignMandor(kebunCode, mandorId);
        events.publishEvent(new MandorAssignedEvent(kebunCode, mandorId));
    }

    private void checkMove(String fromCode, String toCode) {
        if (toCode == null || toCode.isBlank()) {
            throw new IllegalArgumentException("Replacement kebun is required");
        }
        if (fromCode.equals(toCode)) {
            throw new IllegalArgumentException("Replacement kebun must be different from current kebun");
        }
        getByCode(fromCode);
        getByCode(toCode);
    }

    private void rejectOverlap(Kebun kebun) {
        for (Kebun other : kebunRepository.findAllExcept(kebun.code())) {
            if (kebun.overlaps(other)) {
                throw new ConflictException("Kebun coordinates overlap with kebun " + other.code());
            }
        }
    }
}
