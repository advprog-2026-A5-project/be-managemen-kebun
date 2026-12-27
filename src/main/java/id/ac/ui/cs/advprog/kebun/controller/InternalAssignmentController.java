package id.ac.ui.cs.advprog.kebun.controller;

import id.ac.ui.cs.advprog.kebun.dto.MandorKebunAssignmentResponse;
import id.ac.ui.cs.advprog.kebun.dto.SupirKebunAssignmentResponse;
import id.ac.ui.cs.advprog.kebun.service.KebunService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets the other MySawit services look up where a mandor or supir works. */
@RestController
@RequestMapping("/internal")
public class InternalAssignmentController {

    private final KebunService kebunService;

    public InternalAssignmentController(KebunService kebunService) {
        this.kebunService = kebunService;
    }

    @GetMapping("/mandors/{mandorId}/kebun")
    public MandorKebunAssignmentResponse getMandorKebun(@PathVariable Long mandorId) {
        return MandorKebunAssignmentResponse.of(mandorId, kebunService.findByMandor(mandorId));
    }

    @GetMapping("/supirs/{supirId}/kebun")
    public SupirKebunAssignmentResponse getSupirKebun(@PathVariable Long supirId) {
        return SupirKebunAssignmentResponse.of(supirId, kebunService.findBySupir(supirId));
    }
}
