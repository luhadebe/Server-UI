package weshare.controller;

import io.javalin.http.Handler;
import org.javamoney.moneta.Money;
import weshare.model.*;
import weshare.persistence.ExpenseDAO;
import weshare.server.Routes;
import weshare.server.ServiceRegistry;
import weshare.server.WeShareServer;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;

import static io.javalin.plugin.rendering.template.TemplateUtil.model;

public class PaymentRequestsReceivedController {
    public static Handler receive = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        Collection<Expense> expenses = expensesDAO.getListOfExpenses();
        Collection<PaymentRequest> paymentsThatYouNeedToMake = new HashSet<>();
        for(Expense e: expenses){
            for (PaymentRequest p : e.listOfPaymentRequests()) {
                if(p.getPersonWhoShouldPayBack().equals(personLoggedIn))
                    paymentsThatYouNeedToMake.add(p);
            }
        }
        boolean whoDoYouOwe = paymentsThatYouNeedToMake.isEmpty();
        Money totalPaymentRequests = calculateTotalPaymentRequests(paymentsThatYouNeedToMake);
        context.render("paymentrequests_received.html", model("totalPaymentRequests",totalPaymentRequests));
        context.render("paymentrequests_received.html", model("whoDoYouOwe",whoDoYouOwe));
        context.render("paymentrequests_received.html", model("today",DateHelper.TODAY));
        context.render("paymentrequests_received.html", model("yourPaymentRequests",paymentsThatYouNeedToMake));
    };

    public static Handler pay = context -> {
        String id = context.formParamAsClass("id", String.class)
                .check(Objects::nonNull, "Email is required")
                .get();
        UUID paymentRequestID = UUID.fromString(id);
        Payment payed = null;

        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        Collection<Expense> expenses = expensesDAO.getListOfExpenses();
        Collection<PaymentRequest> paymentsThatYouNeedToMake = new HashSet<>();
        for(Expense e: expenses){
            for (PaymentRequest p : e.listOfPaymentRequests()) {
                if(p.getPersonWhoShouldPayBack().equals(personLoggedIn))
                    paymentsThatYouNeedToMake.add(p);
            }
        }

        for(PaymentRequest p: paymentsThatYouNeedToMake){
            if(paymentRequestID.equals(p.getId())) {
                payed = p.pay(personLoggedIn, DateHelper.TODAY);
                break;
            }
        }

        expensesDAO.save(payed.getExpenseForPersonPaying());
        context.redirect(Routes.PAYMENT_RECEIVED);
    };

    private static Money calculateTotalPaymentRequests(Collection<PaymentRequest> paymentRequests) {
        Money grandTotal = Money.of(0, "ZAR");
        for (PaymentRequest p : paymentRequests) {
            if(!p.isPaid())
                grandTotal = grandTotal.add(p.getAmountToPay());
        }
        return grandTotal;
    }
}
