package com.rbdip.bookstore.order;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface OrderRepository extends JpaRepository<Order, Long> {

    /** ЛР4: один запрос вместо N+1. */
    @Query("select distinct o from Order o "
            + "join fetch o.customer "
            + "left join fetch o.items i "
            + "left join fetch i.product "
            + "order by o.id")
    List<Order> findAllWithCustomerAndItems();
}
