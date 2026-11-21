package com.cmiethling.coffeetracker.tracker.product;

import com.cmiethling.coffeetracker.api.model.ProductDto;
import com.cmiethling.coffeetracker.tracker.error.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public List<ProductDto> list() {
        return this.productRepository.findAllByOrderByName().stream().map(ProductService::toDto).toList();
    }

    public ProductDto get(final long id) {
        return toDto(find(id));
    }

    @Transactional
    public ProductDto create(final String name, final int priceCents) {
        return toDto(this.productRepository.save(new Product(name, priceCents)));
    }

    // no save needed: the entity is managed, changes are written on commit
    @Transactional
    public ProductDto update(final long id, final String name, final int priceCents) {
        final var product = find(id);
        product.change(name, priceCents);
        return toDto(product);
    }

    private Product find(final long id) {
        return this.productRepository.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
    }

    private static ProductDto toDto(final Product product) {
        return new ProductDto(Objects.requireNonNull(product.getId()), product.getName(), product.getPriceCents());
    }
}
