package rs.milutinovic.carservice.workorder;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.*;
/** Tests the additive Module 3 migration against pre-extension tables, not the team's entire legacy SQL chain. */
class Module3MigrationTest {
 @Test void migrationPreservesLegacyOrderWithoutInventingHistory() throws Exception {
  try(var c=DriverManager.getConnection("jdbc:h2:mem:module3migration;MODE=MySQL","sa","")) {
   c.createStatement().execute("CREATE TABLE mechanic(id BIGINT PRIMARY KEY)");
   c.createStatement().execute("CREATE TABLE work_order(id BIGINT PRIMARY KEY, mechanic_id BIGINT, notes VARCHAR(1000))");
   c.createStatement().execute("INSERT INTO work_order VALUES(42,NULL,'Existing order')");
   ScriptUtils.executeSqlScript(c,new ClassPathResource("db/migration/V7__module3_workflow.sql"));
   var rs=c.createStatement().executeQuery("SELECT version, workflow_state, notes FROM work_order WHERE id=42");
   assertTrue(rs.next());assertEquals(0,rs.getLong(1));assertNull(rs.getString(2));assertEquals("Existing order",rs.getString(3));
   assertTrue(c.getMetaData().getTables(null,null,"MECHANIC_IDENTITY",null).next());
  }
 }
}
