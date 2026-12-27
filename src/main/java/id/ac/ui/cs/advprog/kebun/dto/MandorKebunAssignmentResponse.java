package id.ac.ui.cs.advprog.kebun.dto;

import id.ac.ui.cs.advprog.kebun.model.Kebun;

import java.util.Optional;

// kebunId is part of the contract with the other services but kebun has no separate id yet, so it is always null.
public record MandorKebunAssignmentResponse(
        Long mandorId, String kebunId, String kebunCode, String kebunName, boolean active) {

    public static MandorKebunAssignmentResponse of(Long mandorId, Optional<Kebun> kebun) {
        return new MandorKebunAssignmentResponse(
                mandorId,
                null,
                kebun.map(Kebun::code).orElse(null),
                kebun.map(Kebun::name).orElse(null),
                kebun.isPresent());
    }
}
