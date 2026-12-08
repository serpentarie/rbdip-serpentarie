package com.rbdip.bookstore.review;

import com.rbdip.bookstore.purchase.PurchaseVerifier;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ЛР4: факт покупки проверяется через PurchaseVerifier. */
@Service
public class ReviewService {

    private static final String ANONYMOUS_AUTHOR = "anonymous";

    private final ReviewRepository reviewRepository;
    private final PurchaseVerifier purchaseVerifier;

    public ReviewService(ReviewRepository reviewRepository, PurchaseVerifier purchaseVerifier) {
        this.reviewRepository = reviewRepository;
        this.purchaseVerifier = purchaseVerifier;
    }

    @Transactional
    public AddedReview addReview(Long productId, String authorName, Integer rating, String comment) {
        boolean verifiedPurchase = purchaseVerifier.hasPurchased(productId);
        String author = authorName == null ? ANONYMOUS_AUTHOR : authorName;
        Review review = reviewRepository.save(new Review(productId, author, rating, comment));
        return new AddedReview(review, verifiedPurchase);
    }

    public List<Review> listReviews(Long productId) {
        return reviewRepository.findByProductId(productId);
    }

    public record AddedReview(Review review, boolean verifiedPurchase) {
    }
}
