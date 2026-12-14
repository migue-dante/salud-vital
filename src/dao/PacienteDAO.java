package dao;

import config.ConexionBD;
import modelo.PacienteResumen;
import modelo.SubtipoPaciente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Acceso a persona y paciente. El SQL lo entrega Kevin (catálogo de consultas). */
public class PacienteDAO {

    // Ficha -> ID: SQL_PACIENTE_BUSCAR | Parámetros: 1) texto (String, se busca con LIKE)
    //          Devuelve: id_persona, num_documento, nombre_completo, categoria
    //          CORRECCIÓN ENTREGA 1 (obs. 3): "categoria" es el discriminador de la especialización
    //          de PACIENTE ('afiliado', 'particular' o 'convenio'), una columna de paciente.
    //          Ya no sale de un JOIN con una tabla tipo_paciente, que se eliminó del modelo.
    private static final String SQL_PACIENTE_BUSCAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    public List<PacienteResumen> buscar(String texto) throws SQLException {
        List<PacienteResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_PACIENTE_BUSCAR)) {
            ps.setString(1, "%" + texto + "%");   // el % lo agrega Java, no la consulta
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));        // lee las columnas exactas de la ficha
                }
            }
        }
        return lista;
    }

    private PacienteResumen mapear(ResultSet rs) throws SQLException {
        return new PacienteResumen(
                rs.getInt("id_persona"),
                rs.getString("num_documento"),
                rs.getString("nombre_completo"),
                SubtipoPaciente.desdeBD(rs.getString("categoria")));   // CORRECCIÓN ENTREGA 1 (obs. 3)
    }
}
