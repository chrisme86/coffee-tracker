package com.cmiethling.coffeetracker.tracker.product;

import com.cmiethling.coffeetracker.api.ProductsApi;
import com.cmiethling.coffeetracker.api.model.ProductDto;
import com.cmiethling.coffeetracker.api.model.ProductRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
@RequiredArgsConstructor
public class ProductController implements ProductsApi {

    private final ProductService productService;

    @Override
    public ResponseEntity<List<ProductDto>> listProducts() {
        return ResponseEntity.ok(this.productService.list());
    }

    // 201 with Location header pointing to the new product
    @Override
    public ResponseEntity<ProductDto> createProduct(final ProductRequestDto productRequestDto) {
        final var product = this.productService.create(productRequestDto.getName(), productRequestDto.getPriceCents());
        final var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(product.getId()).toUri();
        return ResponseEntity.created(location).body(product);
    }

    @Override
    public ResponseEntity<ProductDto> getProduct(final Long productId) {
        return ResponseEntity.ok(this.productService.get(productId));
    }

    @Override
    public ResponseEntity<ProductDto> updateProduct(final Long productId, final ProductRequestDto productRequestDto) {
        return ResponseEntity.ok(this.productService.update(productId, productRequestDto.getName(), productRequestDto.getPriceCents()));
    }
}
