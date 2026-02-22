package com.tiendasara.Tienda.Sara.Services;

import org.springframework.data.jpa.repository.JpaRepository;
import com.tiendasara.Tienda.Sara.Models.Product;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface ProductRepository extends JpaRepository<Product,Integer> {
    @Modifying
    @Transactional
    @Query(value = "DELETE FROM CarritoDetalle WHERE IdProducto = :id", nativeQuery = true)
    void deleteCarritoDetalleByProductId(@Param("id") int id);
}
