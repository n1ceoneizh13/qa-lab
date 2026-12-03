package dev.sweetshop.product;

import dev.sweetshop.ShopException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return products.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public Product require(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Товар не найден"));
    }
}
