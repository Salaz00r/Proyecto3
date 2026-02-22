package com.tiendasara.Tienda.Sara.Controllers;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.List;

import com.tiendasara.Tienda.Sara.Models.Mark;
import com.tiendasara.Tienda.Sara.Models.Product;
import com.tiendasara.Tienda.Sara.Models.ProductDTO;
import com.tiendasara.Tienda.Sara.Services.CategoryRepository;
import com.tiendasara.Tienda.Sara.Services.MarkRepository;
import com.tiendasara.Tienda.Sara.Services.ProductRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.tiendasara.Tienda.Sara.Models.Category;

@Controller
@RequestMapping("products")
public class ProductController {

    @Autowired
    private ProductRepository repo;
    @Autowired
    private CategoryRepository repo2;
    @Autowired
    private MarkRepository repo3;

    @GetMapping({"", "/"})
    public String showProductList(Model model) {
        List<Product> products = repo.findAll(Sort.by(Sort.Direction.DESC, "id"));
        model.addAttribute("products", products);
        return "products/index";
    }

    public List<Category> getListCategories() {
        return repo2.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    public List<Mark> getListMarks() {
        return repo3.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    // ── CREATE ──────────────────────────────────────────────
    @GetMapping("/create")
    public String showCreatePage(Model model) {
        ProductDTO productDto = new ProductDTO();
        model.addAttribute("productDto", productDto);
        model.addAttribute("categories", getListCategories());
        model.addAttribute("marks", getListMarks());
        return "products/CreateProduct";
    }

    @PostMapping("/create")
    public String createProduct(
            @Valid @ModelAttribute("productDto") ProductDTO productDto,
            BindingResult result,
            Model model) {

        if (productDto.getImageFile().isEmpty()) {
            result.addError(new FieldError("productDto", "imageFile", "The image file is required"));
        }

        model.addAttribute("categories", getListCategories());
        model.addAttribute("marks", getListMarks());

        if (result.hasErrors()) {
            return "products/CreateProduct";
        }

        // Guardar imagen
        MultipartFile image = productDto.getImageFile();
        Date createdAt = new Date();
        String storageFileName = createdAt.getTime() + "_" + image.getOriginalFilename();

        try {
            String uploadDir = "public/images/";
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
            try (InputStream inputStream = image.getInputStream()) {
                Files.copy(inputStream, Paths.get(uploadDir + storageFileName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            System.out.println("Exception imagen: " + e.getMessage());
        }

        // Guardar producto
        Product product = new Product();
        product.setDescription(productDto.getDescription());
        product.setPrice(productDto.getPrice());
        product.setAmount(productDto.getAmount());
        product.setCategory(repo2.findById(productDto.getCategoryId()).orElse(null));
        product.setMark(repo3.findById(productDto.getMarkId()).orElse(null));
        product.setCreatedAt(createdAt);
        product.setImageFileName(storageFileName);

        repo.save(product);
        return "redirect:/products";
    }

    // ── EDIT ────────────────────────────────────────────────
    @GetMapping("/edit")
    public String showEditPage(Model model, @RequestParam("id") Integer id) {
        try {
            Product product = repo.findById(id).get();
            model.addAttribute("product", product);
            model.addAttribute("categories", getListCategories());
            model.addAttribute("marks", getListMarks());

            ProductDTO productDto = new ProductDTO();
            productDto.setDescription(product.getDescription());
            productDto.setPrice(product.getPrice());
            productDto.setAmount(product.getAmount());
            // ← guarda solo los ids, no los objetos
            productDto.setCategoryId(product.getCategory() != null ? product.getCategory().getId() : 0);
            productDto.setMarkId(product.getMark() != null ? product.getMark().getId() : 0);

            model.addAttribute("productDto", productDto);
        } catch (Exception e) {
            System.out.println("Exception: " + e.getMessage());
            return "redirect:/products";
        }
        return "products/EditProduct";
    }

    @PostMapping("/edit")
    public String updateProduct(
            Model model,
            @RequestParam int id,
            @Valid @ModelAttribute("productDto") ProductDTO productDto,
            BindingResult result) {

        try {
            Product product = repo.findById(id).get();
            model.addAttribute("product", product);
            model.addAttribute("categories", getListCategories());
            model.addAttribute("marks", getListMarks());

            if (result.hasErrors()) {
                return "products/EditProduct";
            }

            if (!productDto.getImageFile().isEmpty()) {
                // Borrar imagen anterior
                String uploadDir = "public/images/";
                try {
                    Files.delete(Paths.get(uploadDir + product.getImageFileName()));
                } catch (IOException e) {
                    System.out.println("No se pudo borrar imagen: " + e.getMessage());
                }

                // Guardar nueva imagen
                MultipartFile image = productDto.getImageFile();
                Date createdAt = new Date();
                String storageFileName = createdAt.getTime() + "_" + image.getOriginalFilename();
                try (InputStream inputStream = image.getInputStream()) {
                    Files.copy(inputStream, Paths.get(uploadDir + storageFileName), StandardCopyOption.REPLACE_EXISTING);
                }
                product.setImageFileName(storageFileName);
            }

            product.setDescription(productDto.getDescription());
            product.setPrice(productDto.getPrice());
            product.setAmount(productDto.getAmount());
            product.setCategory(repo2.findById(productDto.getCategoryId()).orElse(null));
            product.setMark(repo3.findById(productDto.getMarkId()).orElse(null));
            repo.save(product);

        } catch (Exception e) {
            System.out.println("Exception: " + e.getMessage());
        }
        return "redirect:/products";
    }

    // ── DELETE ──────────────────────────────────────────────
    @GetMapping("/delete")
    public String deleteProduct(@RequestParam int id) {
        try {
            Product product = repo.findById(id).get();

            repo.deleteCarritoDetalleByProductId(id);

            try {
                Files.delete(Paths.get("public/images/" + product.getImageFileName()));
            } catch (Exception ex) {
                System.out.println("Exception imagen: " + ex.getMessage());
            }

            repo.delete(product);
        } catch (Exception e) {
            System.out.println("Exception: " + e.getMessage());
        }
        return "redirect:/products";
    }
}