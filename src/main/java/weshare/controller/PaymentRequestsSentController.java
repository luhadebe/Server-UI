package weshare.controller;

import io.javalin.http.Handler;
import org.javamoney.moneta.Money;
import weshare.model.*;
import weshare.persistence.ExpenseDAO;
import weshare.server.Routes;
import weshare.server.ServiceRegistry;
import weshare.server.WeShareServer;

import javax.money.MonetaryAmount;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import static io.javalin.plugin.rendering.template.TemplateUtil.model;

public class PaymentRequestsSentController {
    static String expenseId;
    public static Handler send = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        Collection<PaymentRequest> paymentRequests = expensesDAO.findPaymentRequestsSent(personLoggedIn);
        Money totalPaymentRequests = calculateTotalPaymentRequests(paymentRequests);
        boolean areYouOwed = paymentRequests.isEmpty() ? true:false;
        context.render("paymentrequests_sent.html", model("today",DateHelper.TODAY));
        context.render("paymentrequests_sent.html", model("paymentRequests",paymentRequests));
        context.render("paymentrequests_sent.html",model("areYouOwed",areYouOwed));
        context.render("paymentrequests_sent.html", model("totalPaymentRequests", totalPaymentRequests));
    };

    public static Handler viewPaymentRequests = context -> {
        expenseId = context.queryParam("expenseId");
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        Collection<Expense> expenses = expensesDAO.findExpensesForPerson(personLoggedIn);

        Expense expense = null;
        for (Expense e: expenses){
            if(e.getId().toString().equals(expenseId)){
                expense = e;
                break;
            }
        }
        Collection<PaymentRequest> paymentRequests = expense.listOfPaymentRequests();
        Money totalPaymentRequests = calculateTotalPaymentRequests(paymentRequests);


        Map<String, Object> viewModel = Map.of(
                "expense", expense,
                "totalPaymentRequests", totalPaymentRequests,
                "paymentRequests", paymentRequests
        );

        context.render("paymentrequest.html", viewModel);
    };


    public static Handler submitPaymentRequest = context -> {
        String email = context.formParamAsClass("email", String.class)
                .check(Objects::nonNull, "Email is required")
                .get();
        Integer amount  = context.formParamAsClass("amount", Integer.class)
                .check(Objects::nonNull, "Amount is required")
                .get();
        String date = context.formParamAsClass("due_date", String.class)
                .check(Objects::nonNull, "Date is required")
                .get();


        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        Collection<Expense> expenses = expensesDAO.findExpensesForPerson(personLoggedIn);


        Expense expense = null;
        for (Expense e: expenses){
            if(e.getId().toString().equals(expenseId)){
                expense = e;
                break;
            }
        }
        Person personPaying = new Person(email);

        MonetaryAmount mAmount = MoneyHelper.amountOf(amount);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate lDate = LocalDate.parse(date, formatter);
        expense.requestPayment(personPaying,mAmount,lDate);

        context.redirect(Routes.PAYMENT_REQUEST_PAY + "?expenseId=" + expenseId);
    };

    private static Money calculateTotalPaymentRequests(Collection<PaymentRequest> paymentRequests) {
        Money grandTotal = Money.of(0, "ZAR");
        for (PaymentRequest p : paymentRequests) {
            grandTotal = grandTotal.add(p.getAmountToPay());
        }
        return grandTotal;
    }
}

