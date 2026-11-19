package com.cmiethling.coffeetracker.tracker.product;

import com.cmiethling.coffeetracker.api.ProductsApi;
import com.cmiethling.coffeetracker.api.model.Product;
import com.cmiethling.coffeetracker.api.model.ProductRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class ProductController implements ProductsApi {

    @Override
    public ResponseEntity<List<Product>> listProducts() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Product> createProduct(final ProductRequest productRequest) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Product> getProduct(final Long productId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Product> updateProduct(final Long productId, final ProductRequest productRequest) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
