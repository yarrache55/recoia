package com.recoia.activity.grpc;

import com.recoia.activity.entities.BookView;
import com.recoia.activity.entities.Favorite;
import com.recoia.activity.entities.Rating;
import com.recoia.activity.entities.RecommendationFeedback;
import com.recoia.activity.repositories.BookViewRepository;
import com.recoia.activity.repositories.FavoriteRepository;
import com.recoia.activity.repositories.FeedbackRepository;
import com.recoia.activity.repositories.RatingRepository;
import com.recoia.grpc.activity.ActivityServiceGrpc;
import com.recoia.grpc.activity.FeedbackMessage;
import com.recoia.grpc.activity.RatingMessage;
import com.recoia.grpc.activity.StudentActivity;
import com.recoia.grpc.activity.StudentActivityRequest;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;

/**
 * gRPC implementation of activity.proto.
 * recommendation-service calls it to know what a student liked or rejected.
 */
@Component
public class ActivityGrpcService extends ActivityServiceGrpc.ActivityServiceImplBase {

    private final RatingRepository ratingRepository;
    private final FavoriteRepository favoriteRepository;
    private final BookViewRepository viewRepository;
    private final FeedbackRepository feedbackRepository;

    public ActivityGrpcService(RatingRepository ratingRepository, FavoriteRepository favoriteRepository,
                               BookViewRepository viewRepository, FeedbackRepository feedbackRepository) {
        this.ratingRepository = ratingRepository;
        this.favoriteRepository = favoriteRepository;
        this.viewRepository = viewRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Override
    public void getStudentActivity(StudentActivityRequest request, StreamObserver<StudentActivity> responseObserver) {
        long studentId = request.getStudentId();
        StudentActivity.Builder activity = StudentActivity.newBuilder();

        for (Rating r : ratingRepository.findByStudentId(studentId)) {
            activity.addRatings(RatingMessage.newBuilder().setBookId(r.getBookId()).setStars(r.getStars()));
        }
        for (Favorite f : favoriteRepository.findByStudentId(studentId)) {
            activity.addFavoriteBookIds(f.getBookId());
        }
        viewRepository.findByStudentId(studentId).stream()
                .map(BookView::getBookId).distinct()
                .forEach(activity::addViewedBookIds);
        for (RecommendationFeedback fb : feedbackRepository.findByStudentId(studentId)) {
            activity.addFeedback(FeedbackMessage.newBuilder().setBookId(fb.getBookId()).setAccepted(fb.isAccepted()));
        }

        responseObserver.onNext(activity.build());
        responseObserver.onCompleted();
    }
}
