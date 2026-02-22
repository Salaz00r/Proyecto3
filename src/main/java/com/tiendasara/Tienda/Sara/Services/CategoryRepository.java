package com.tiendasara.Tienda.Sara.Services;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tiendasara.Tienda.Sara.Models.Category;


public interface CategoryRepository extends JpaRepository<Category, Integer> {

}
