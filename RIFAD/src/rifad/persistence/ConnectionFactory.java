package rifad.persistence;

import java.sql.SQLException;

/** Opens connections for a given database user (admin, user1, ...). */
public interface ConnectionFactory {
    DbConnection open(String dbUser) throws SQLException;
}
