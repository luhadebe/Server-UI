package weshare.controller;

import io.javalin.http.Handler;
import org.javamoney.moneta.Money;
import org.javamoney.moneta.function.MonetaryFunctions;
import org.jetbrains.annotations.NotNull;
import weshare.model.Expense;
import weshare.model.MoneyHelper;
import weshare.model.PaymentRequest;
import weshare.model.Person;
import weshare.persistence.ExpenseDAO;
import weshare.server.Routes;
import weshare.server.ServiceRegistry;
import weshare.server.WeShareServer;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static io.javalin.plugin.rendering.template.TemplateUtil.model;
import static weshare.model.MoneyHelper.ZERO_RANDS;
import static weshare.model.MoneyHelper.amountOf;

public class ExpensesController {

    public static final Handler view = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        Collection<Expense> expenses = expensesDAO.findExpensesForPerson(personLoggedIn);
        Money grandTotal = calculateGrandTotal(expenses);
        boolean expensesPaid = checkIfExpensesPaid(expenses);

        Map<String, Object> viewModel = Map.of(
                "expenses", expenses,
                "grand_total", grandTotal,
                "expensesPaid", expensesPaid
        );

        context.render("expenses.html", viewModel);
    };

    public static final Handler viewNewExpensesForm = context -> {
        context.render("newexpense.html");
    };

    public static Handler addNewExpense = context -> {
        String description = context.formParamAsClass("description", String.class)
                .check(Objects::nonNull, "Description is required")
                .get();
        Integer amount  = context.formParamAsClass("amount", Integer.class)
                .check(Objects::nonNull, "Amount is required")
                .get();
        String date = context.formParamAsClass("date", String.class)
                .check(Objects::nonNull, "Date is required")
                .get();

        MonetaryAmount mAmount = MoneyHelper.amountOf(amount);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate lDate = LocalDate.parse(date, formatter);

        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);

        Expense newExpense = new Expense(personLoggedIn, description, mAmount, lDate);
        expensesDAO.save(newExpense);

        context.sessionAttribute(WeShareServer.SESSION_USER_KEY, personLoggedIn);
        context.redirect(Routes.EXPENSES);
    };


    private static Money calculateGrandTotal(Collection<Expense> expenses) {
        Money grandTotal = Money.of(0, "ZAR");
        for (Expense e : expenses) {
            grandTotal = grandTotal.add(e.getAmount());
        }
        return grandTotal;
    }

    private static boolean checkIfExpensesPaid(Collection<Expense> expenses) {
        boolean areExpensesPaid = false;
        for (Expense e : expenses) {
            if(e.isFullyPaidByOthers()) {
                areExpensesPaid = true;
                return areExpensesPaid;
            }

        }
        return expenses.isEmpty();
    }

}