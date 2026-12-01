package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.Transaction;
import in.guvi.fraud.model.User;
import in.guvi.fraud.service.DetectionService;
import in.guvi.fraud.service.MlFraudModel;
import in.guvi.fraud.service.PasswordHasher;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DetectionServiceAndDaoTest {

    @BeforeEach
    void initMemoryDb() {
        Database.initialize("jdbc:h2:mem:detectx_unit;DB_CLOSE_DELAY=-1", false);
    }

    @AfterEach
    void cleanupDb() throws Exception {
        try (var c = Database.getConnection(); var s = c.createStatement()) {
            s.execute("DROP ALL OBJECTS");
        }
        Database.closePool();
    }

    @Test
    void seedsDefaultAccountsAndLocationsAndEnforcesOwnership() throws Exception {
        UserDao userDao = new UserDao();
        User demoUser = userDao.findByUsername("user");
        User demoAdmin = userDao.findByUsername("admin");

        assertNotNull(demoUser);
        assertNotNull(demoAdmin);
        assertEquals("user", demoUser.role);
        assertEquals("admin", demoAdmin.role);
        assertTrue(PasswordHasher.verify("user123", demoUser.passwordHash));
        assertTrue(PasswordHasher.verify("admin123", demoAdmin.passwordHash));

        User secondUser = userDao.createUser("alice", "Alice Verma", PasswordHasher.hash("alice123"), "user", "CUST-2001");
        assertNotNull(secondUser);

        TransactionDao txDao = new TransactionDao();
        SettingsDao settingsDao = new SettingsDao();
        LocationDao locationDao = new LocationDao();
        MlFraudModel model = new MlFraudModel();
        model.train();

        DetectionService detector = new DetectionService(txDao, model, settingsDao, locationDao);

        Transaction lowRisk = new Transaction();
        lowRisk.userId = demoUser.id;
        lowRisk.customerId = demoUser.customerId;
        lowRisk.amount = new BigDecimal("500.00");
        lowRisk.paymentMethod = "UPI";
        lowRisk.location = "Bengaluru";
        detector.evaluate(lowRisk);
        long lowId = txDao.save(lowRisk);
        assertEquals("APPROVED", lowRisk.decision);

        Transaction highRisk = new Transaction();
        highRisk.userId = secondUser.id;
        highRisk.customerId = secondUser.customerId;
        highRisk.amount = new BigDecimal("85000.00");
        highRisk.paymentMethod = "Gift Card";
        highRisk.location = "Unknown / VPN";
        detector.evaluate(highRisk);
        long highId = txDao.save(highRisk);
        assertEquals("REVIEW", highRisk.decision);

        // User isolation check (G1)
        assertNotNull(txDao.findByIdForOwner(lowId, demoUser.id, demoUser.customerId));
        assertNull(txDao.findByIdForOwner(highId, demoUser.id, demoUser.customerId));
        List<Transaction> demoList = txDao.listByUser(demoUser.id, demoUser.customerId, 50);
        assertEquals(1, demoList.size());
        assertEquals(lowId, demoList.get(0).id);

        // Admin review workflow (G10)
        txDao.review(highId, "FRAUD", "Confirmed card testing", "admin");
        Transaction reviewed = txDao.findById(highId);
        assertTrue(reviewed.reviewed);
        assertEquals("FRAUD", reviewed.reviewOutcome);
        assertEquals("admin", reviewed.reviewedBy);
        assertNotNull(reviewed.reviewedAt);

        // Search & filter (G11)
        assertEquals(1, txDao.countSearch("CUST-2001", "REVIEW", "FRAUD"));
        assertEquals(1, txDao.countSearch("", "APPROVED", "UNREVIEWED"));
    }
}
