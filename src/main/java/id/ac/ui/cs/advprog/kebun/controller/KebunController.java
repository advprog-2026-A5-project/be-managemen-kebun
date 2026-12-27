package id.ac.ui.cs.advprog.kebun.controller;

import id.ac.ui.cs.advprog.kebun.dto.KebunDetailResponse;
import id.ac.ui.cs.advprog.kebun.dto.MandorAssignmentRequest;
import id.ac.ui.cs.advprog.kebun.dto.MandorReassignmentRequest;
import id.ac.ui.cs.advprog.kebun.dto.SupirAssignmentRequest;
import id.ac.ui.cs.advprog.kebun.dto.SupirReassignmentRequest;
import id.ac.ui.cs.advprog.kebun.dto.SupirResponse;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import id.ac.ui.cs.advprog.kebun.service.KebunService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/kebun")
public class KebunController {

    private final KebunService kebunService;

    public KebunController(KebunService kebunService) {
        this.kebunService = kebunService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Kebun create(@RequestBody Kebun kebun) {
        return kebunService.create(kebun);
    }

    @GetMapping
    public List<Kebun> search(@RequestParam(defaultValue = "") String name,
                              @RequestParam(defaultValue = "") String code) {
        return kebunService.search(name, code);
    }

    @GetMapping("/{code}")
    public Kebun getByCode(@PathVariable String code) {
        return kebunService.getByCode(code);
    }

    @GetMapping("/{code}/detail")
    public KebunDetailResponse getDetail(@PathVariable String code) {
        return kebunService.getDetail(code);
    }

    @GetMapping("/{code}/supir")
    public List<SupirResponse> findSupir(@PathVariable String code,
                                         @RequestParam(defaultValue = "") String name) {
        return kebunService.findSupir(code, name);
    }

    @PutMapping("/{code}")
    public Kebun update(@PathVariable String code, @RequestBody Kebun kebun) {
        return kebunService.update(code, kebun);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code) {
        kebunService.delete(code);
    }

    @PostMapping("/{code}/mandor/assign")
    public Map<String, String> assignMandor(@PathVariable String code, @RequestBody MandorAssignmentRequest request) {
        kebunService.assignMandor(code, request.mandorId());
        return Map.of("message", "Mandor assigned");
    }

    @PostMapping("/{code}/mandor/reassign")
    public Map<String, String> reassignMandor(@PathVariable String code, @RequestBody MandorReassignmentRequest request) {
        kebunService.reassignMandor(code, request.mandorId(), request.replacementKebunCode());
        return Map.of("message", "Mandor reassigned to another kebun");
    }

    @PostMapping("/{code}/supir/assign")
    public Map<String, String> assignSupir(@PathVariable String code, @RequestBody SupirAssignmentRequest request) {
        kebunService.assignSupir(code, request.supirId());
        return Map.of("message", "Supir assigned");
    }

    @PostMapping("/{code}/supir/reassign")
    public Map<String, String> reassignSupir(@PathVariable String code, @RequestBody SupirReassignmentRequest request) {
        kebunService.reassignSupir(code, request.supirId(), request.replacementKebunCode());
        return Map.of("message", "Supir reassigned to another kebun");
    }
}
