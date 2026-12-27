package id.ac.ui.cs.advprog.kebun.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.io.UncheckedIOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class KebunRepository {

    // Any constant works, as long as nothing else in this database uses the same key.
    private static final long KEBUN_LOCK_KEY = 20260504L;

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public KebunRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    /** Blocks other writers until the current transaction ends. */
    public void lockForWrite() {
        jdbc.query("SELECT pg_advisory_xact_lock(?)", rs -> { }, KEBUN_LOCK_KEY);
    }

    public Optional<Kebun> findByCode(String code) {
        return jdbc.query("SELECT * FROM kebun WHERE code = ?", this::mapKebun, code)
                .stream().findFirst();
    }

    public List<Kebun> search(String name, String code) {
        return jdbc.query("""
                SELECT * FROM kebun
                WHERE name ILIKE ? AND code ILIKE ?
                ORDER BY code
                """, this::mapKebun, "%" + name + "%", "%" + code + "%");
    }

    public List<Kebun> findAllExcept(String code) {
        return jdbc.query("SELECT * FROM kebun WHERE code <> ?", this::mapKebun, code);
    }

    public void insert(Kebun kebun) {
        jdbc.update("INSERT INTO kebun (code, name, luas, coordinates_json) VALUES (?, ?, ?, ?)",
                kebun.code(), kebun.name(), kebun.luas(), toJson(kebun.coordinates()));
    }

    public void update(Kebun kebun) {
        jdbc.update("UPDATE kebun SET name = ?, luas = ?, coordinates_json = ? WHERE code = ?",
                kebun.name(), kebun.luas(), toJson(kebun.coordinates()), kebun.code());
    }

    public void delete(String code) {
        jdbc.update("DELETE FROM kebun WHERE code = ?", code);
    }

    public Optional<String> findMandorId(String kebunCode) {
        return jdbc.queryForList("SELECT mandor_id FROM kebun_mandor WHERE kebun_code = ?", String.class, kebunCode)
                .stream().findFirst();
    }

    public Optional<Kebun> findByMandorId(String mandorId) {
        return jdbc.query("""
                SELECT k.* FROM kebun k
                JOIN kebun_mandor km ON km.kebun_code = k.code
                WHERE km.mandor_id = ?
                """, this::mapKebun, mandorId)
                .stream().findFirst();
    }

    /** One mandor per kebun and one kebun per mandor, so both old links are cleared first. */
    public void assignMandor(String kebunCode, String mandorId) {
        jdbc.update("DELETE FROM kebun_mandor WHERE kebun_code = ? OR mandor_id = ?", kebunCode, mandorId);
        jdbc.update("INSERT INTO kebun_mandor (kebun_code, mandor_id) VALUES (?, ?)", kebunCode, mandorId);
    }

    public List<String> findSupirIds(String kebunCode) {
        return jdbc.queryForList("SELECT supir_id FROM kebun_supir WHERE kebun_code = ? ORDER BY supir_id",
                String.class, kebunCode);
    }

    public Optional<Kebun> findBySupirId(String supirId) {
        return jdbc.query("""
                SELECT k.* FROM kebun k
                JOIN kebun_supir ks ON ks.kebun_code = k.code
                WHERE ks.supir_id = ?
                """, this::mapKebun, supirId)
                .stream().findFirst();
    }

    /** A kebun can have many supir, but a supir only works at one kebun. */
    public void assignSupir(String kebunCode, String supirId) {
        jdbc.update("DELETE FROM kebun_supir WHERE supir_id = ?", supirId);
        jdbc.update("INSERT INTO kebun_supir (kebun_code, supir_id) VALUES (?, ?)", kebunCode, supirId);
    }

    private Kebun mapKebun(ResultSet rs, int rowNum) throws SQLException {
        return new Kebun(
                rs.getString("name"),
                rs.getString("code"),
                rs.getDouble("luas"),
                fromJson(rs.getString("coordinates_json")));
    }

    private String toJson(List<Kebun.Point> points) {
        try {
            return objectMapper.writeValueAsString(points);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }

    private List<Kebun.Point> fromJson(String json) {
        try {
            return List.of(objectMapper.readValue(json, Kebun.Point[].class));
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }
}
