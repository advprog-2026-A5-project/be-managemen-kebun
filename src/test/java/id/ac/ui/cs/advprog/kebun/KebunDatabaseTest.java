package id.ac.ui.cs.advprog.kebun;

import id.ac.ui.cs.advprog.kebun.exception.ConflictException;
import id.ac.ui.cs.advprog.kebun.integration.AuthClient;
import id.ac.ui.cs.advprog.kebun.integration.HasilPanenClient;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import id.ac.ui.cs.advprog.kebun.model.Kebun.Point;
import id.ac.ui.cs.advprog.kebun.service.KebunService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Needs a PostgreSQL database that may be wiped, so it only runs when KEBUN_TEST_DB_URL is set. */
@EnabledIfEnvironmentVariable(named = "KEBUN_TEST_DB_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=${KEBUN_TEST_DB_URL}",
        "mysawit.security.jwt-secret=only-used-in-tests-only-used-in-tests",
        "mysawit.security.internal-api-token=internal-token"
})
class KebunDatabaseTest {

    @Autowired
    private KebunService service;

    @Autowired
    private JdbcTemplate jdbc;

    @MockBean
    private AuthClient authClient;

    @MockBean
    private HasilPanenClient hasilPanenClient;

    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE kebun CASCADE");
        when(authClient.requireMandor(anyString())).thenAnswer(call -> call.getArgument(0));
        when(authClient.requireSupir(anyString())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void savesUpdatesAndDeletes() {
        service.create(kebun("KB001", 0));
        Kebun changed = new Kebun("Kebun Baru", "KB001", 3.5, kebun("KB001", 2).coordinates());
        service.update("KB001", changed);

        assertEquals(changed, service.getByCode("KB001"));

        service.delete("KB001");
        assertTrue(service.search("", "").isEmpty());
    }

    @Test
    void searchIgnoresCase() {
        service.create(kebun("KB001", 0));
        service.create(kebun("RIAU-1", 100));

        assertEquals(List.of("RIAU-1"), service.search("", "riau").stream().map(Kebun::code).toList());
        assertEquals(List.of("KB001"), service.search("KEBUN KB", "").stream().map(Kebun::code).toList());
    }

    @Test
    void mandorIsAlwaysLinkedToOneKebun() {
        service.create(kebun("KB001", 0));
        service.create(kebun("KB002", 100));

        service.assignMandor("KB001", "7");
        assertThrows(ConflictException.class, () -> service.delete("KB001"));

        service.reassignMandor("KB001", "7", "KB002");
        assertEquals(Optional.of("KB002"), service.findByMandor(7L).map(Kebun::code));
        service.delete("KB001");
    }

    @Test
    void kebunCanHaveSeveralSupir() {
        service.create(kebun("KB001", 0));
        service.create(kebun("KB002", 100));

        service.assignSupir("KB001", "9");
        service.assignSupir("KB001", "10");
        service.reassignSupir("KB001", "9", "KB002");

        assertEquals(List.of("10"), service.getDetail("KB001").supirIds());
        assertEquals(Optional.of("KB002"), service.findBySupir(9L).map(Kebun::code));
    }

    @Test
    void onlyOneOfManyOverlappingRequestsWins() throws Exception {
        int requests = 8;
        List<Callable<Kebun>> tasks = new ArrayList<>();
        for (int i = 0; i < requests; i++) {
            Kebun kebun = kebun("KB" + i, i);
            tasks.add(() -> service.create(kebun));
        }

        int rejected = 0;
        try (ExecutorService pool = Executors.newFixedThreadPool(requests)) {
            for (Future<Kebun> result : pool.invokeAll(tasks)) {
                try {
                    result.get();
                } catch (ExecutionException e) {
                    assertInstanceOf(ConflictException.class, e.getCause());
                    rejected++;
                }
            }
        }

        assertEquals(requests - 1, rejected);
        assertEquals(1, service.search("", "").size());
    }

    private static Kebun kebun(String code, double x) {
        return new Kebun("Kebun " + code, code, 1,
                List.of(new Point(x, 0), new Point(x + 10, 0), new Point(x + 10, 10), new Point(x, 10)));
    }
}
