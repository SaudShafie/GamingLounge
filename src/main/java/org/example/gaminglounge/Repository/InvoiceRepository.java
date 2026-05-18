package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Integer> {

    Invoice findInvoiceById(Integer id);

    Invoice findByReservationId(Integer reservationId);
}
