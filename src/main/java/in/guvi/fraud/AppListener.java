package in.guvi.fraud;

import in.guvi.fraud.dao.*;
import in.guvi.fraud.db.Database;
import in.guvi.fraud.service.DetectionService;
import in.guvi.fraud.service.MlFraudModel;
import in.guvi.fraud.service.RuleEngine;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent e) {
        Database.initialize();

        TransactionDao txDao = new TransactionDao();
        UserDao userDao = new UserDao();
        SettingsDao settingsDao = new SettingsDao();
        LocationDao locationDao = new LocationDao();
        AuditDao auditDao = new AuditDao();
        ModelRunDao modelRunDao = new ModelRunDao();
        RuleEngine ruleEngine = new RuleEngine();

        MlFraudModel model = new MlFraudModel();
        try {
            model.train(txDao.listReviewedLabeled(), locationDao, "startup", modelRunDao);
        } catch (Exception ex) {
            throw new IllegalStateException("ML model training failed", ex);
        }

        ServletContext ctx = e.getServletContext();
        ctx.setAttribute("dao", txDao);
        ctx.setAttribute("userDao", userDao);
        ctx.setAttribute("settingsDao", settingsDao);
        ctx.setAttribute("locationDao", locationDao);
        ctx.setAttribute("auditDao", auditDao);
        ctx.setAttribute("modelRunDao", modelRunDao);
        ctx.setAttribute("ruleEngine", ruleEngine);
        ctx.setAttribute("model", model);
        ctx.setAttribute("detector", new DetectionService(txDao, model, settingsDao, locationDao, ruleEngine));
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        Database.closePool();
    }
}
