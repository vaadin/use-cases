package com.example.uc9;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.example.uc9.Order.Status;

import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;

/**
 * The backend of UC9: an in-memory order table queried page by page, as a
 * database would be. The grid only ever asks for the rows it renders; the copy
 * asks for every matching row.
 */
final class Orders {

    static final int ORDER_COUNT = 1500;

    private static final List<Order> ORDERS = generate(ORDER_COUNT);

    private Orders() {
    }

    /**
     * The orders matching {@code filter}, sorted by {@code sortOrders}, from
     * {@code offset}, at most {@code limit} of them.
     */
    static Stream<Order> fetch(String filter, List<QuerySortOrder> sortOrders,
            int offset, int limit) {
        return ORDERS.stream().filter(order -> matches(order, filter))
                .sorted(comparator(sortOrders)).skip(offset).limit(limit);
    }

    /** The number of orders matching {@code filter}. */
    static int count(String filter) {
        return (int) ORDERS.stream().filter(order -> matches(order, filter))
                .count();
    }

    /**
     * Orders by the given sort properties, then by order number, so rows that
     * tie on every sort property keep a stable order.
     */
    static Comparator<Order> comparator(List<QuerySortOrder> sortOrders) {
        Comparator<Order> result = (a, b) -> 0;
        for (QuerySortOrder sortOrder : sortOrders) {
            Comparator<Order> property = byProperty(sortOrder.getSorted());
            result = result.thenComparing(
                    sortOrder.getDirection() == SortDirection.DESCENDING
                            ? property.reversed()
                            : property);
        }
        return result.thenComparingInt(Order::number);
    }

    private static Comparator<Order> byProperty(String property) {
        return switch (property) {
        case "number" -> Comparator.comparingInt(Order::number);
        case "customer" -> Comparator.comparing(Order::customer);
        case "product" -> Comparator.comparing(Order::product);
        case "quantity" -> Comparator.comparingInt(Order::quantity);
        case "total" -> Comparator.comparing(Order::total);
        case "status" -> Comparator.comparing(Order::status);
        case "ordered" -> Comparator.comparing(Order::ordered);
        default -> throw new IllegalArgumentException(
                "Unknown sort property " + property);
        };
    }

    private static boolean matches(Order order, String filter) {
        if (filter.isBlank()) {
            return true;
        }
        String needle = filter.strip().toLowerCase(Locale.ROOT);
        return order.customer().toLowerCase(Locale.ROOT).contains(needle)
                || order.product().toLowerCase(Locale.ROOT).contains(needle)
                || order.status().label().toLowerCase(Locale.ROOT)
                        .contains(needle);
    }

    private static List<Order> generate(int count) {
        String[] customers = { "Northwind Traders", "Contoso Ltd", "Initech",
                "Umbrella Corp", "Globex", "Hooli", "Acme Inc", "Soylent Foods",
                "Stark Industries", "Wayne Enterprises", "Tyrell Corp",
                "Cyberdyne Systems" };
        String[] products = { "Desk lamp", "Office chair", "Standing desk",
                "Monitor arm", "Keyboard", "Headset", "Webcam", "Notebook pack",
                "Whiteboard", "Cable kit" };
        int[] unitCents = { 3490, 18900, 54900, 7990, 6490, 9990, 5990, 1290,
                12900, 1990 };
        Status[] statuses = Status.values();
        LocalDate first = LocalDate.of(2026, 1, 2);
        return IntStream.range(0, count).mapToObj(i -> {
            int product = (i * 7) % products.length;
            int quantity = 1 + (i * 13) % 9;
            BigDecimal total = BigDecimal
                    .valueOf((long) unitCents[product] * quantity, 2);
            return new Order(10001 + i, customers[(i * 5) % customers.length],
                    products[product], quantity, total,
                    statuses[(i * 3 + i / 7) % statuses.length],
                    first.plusDays(i / 5));
        }).toList();
    }
}
