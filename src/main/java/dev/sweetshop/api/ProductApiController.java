package dev.sweetshop.api;

import dev.sweetshop.api.ApiModels.ProductDto;
import dev.sweetshop.product.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductApiController {

    private final ProductService productService;

    public ProductApiController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductDto> all() {
        return productService.findAll().stream().map(ProductDto::from).toList();
    }

    @GetMapping("/{id}")
    public ProductDto one(@PathVariable Long id) {
        return ProductDto.from(productService.require(id));
    }
}
