package weshare.server;

import weshare.controller.*;

import static io.javalin.apibuilder.ApiBuilder.get;
import static io.javalin.apibuilder.ApiBuilder.post;

public class Routes {
    public static final String LOGIN_PAGE = "/";
    public static final String LOGIN_ACTION = "/login.action";
    public static final String LOGOUT = "/logout";
    public static final String EXPENSES = "/expenses";
    public static final String NEWEXPENSES = "/newexpense";
    public static final String ADD_EXPENSE = "/expense.action";
    public static final String PAYMENT_REQUESTS = "/paymentrequests_sent";
    public static final String PAYMENT_REQUEST_PAY = "/paymentrequest";
    public static final String PAYMENT_REQUEST_ACTION = "/paymentrequest.action";
    public static final String PAYMENT_RECEIVED = "/paymentrequests_received";
    public static final String PAYMENT_ACTION = "/payment.action";

    public static void configure(WeShareServer server) {
        server.routes(() -> {
            post(LOGIN_ACTION,  PersonController.login);
            get(LOGOUT,         PersonController.logout);
            get(EXPENSES,           ExpensesController.view);
            get(NEWEXPENSES,        ExpensesController.viewNewExpensesForm);
            post(ADD_EXPENSE, ExpensesController.addNewExpense);
            get(PAYMENT_REQUESTS,   PaymentRequestsSentController.send);
            get(PAYMENT_REQUEST_PAY, PaymentRequestsSentController.viewPaymentRequests);
            post(PAYMENT_REQUEST_ACTION, PaymentRequestsSentController.submitPaymentRequest);
            get(PAYMENT_RECEIVED,   PaymentRequestsReceivedController.receive);
            post(PAYMENT_ACTION, PaymentRequestsReceivedController.pay);
        });
    }
}

