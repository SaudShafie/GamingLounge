package org.example.gaminglounge.Service;

import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Snack;
import org.example.gaminglounge.Repository.SnackRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SnackService {

    private final SnackRepository snackRepository;
    private final UserService userService;

    public SnackService(SnackRepository snackRepository, UserService userService) {
        this.snackRepository = snackRepository;
        this.userService = userService;
    }

    public List<Snack> getSnacks() {
        List<Snack> snacks = snackRepository.findAll();
        if (snacks.isEmpty()) {
            throw new ApiException("Snacks not found");
        }
        return snacks;
    }

    public void addSnack(Integer staffUserId, Snack snack) {
        userService.requireEmployeeOrAdmin(staffUserId);
        applyAvailabilityFromStock(snack);
        snackRepository.save(snack);
    }

    public void deleteSnack(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Snack snack = snackRepository.findSnackById(id);
        if (snack == null) {
            throw new ApiException("Snack not found");
        }
        snackRepository.delete(snack);
    }

    public void updateSnack(Integer id, Integer staffUserId, Snack snack) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Snack existing = snackRepository.findSnackById(id);
        if (existing == null) {
            throw new ApiException("Snack not found");
        }
        existing.setSnackName(snack.getSnackName());
        existing.setCategory(snack.getCategory());
        existing.setPrice(snack.getPrice());
        existing.setQuantity(snack.getQuantity());
        applyAvailabilityFromStock(existing);
        snackRepository.save(existing);
    }

    private static void applyAvailabilityFromStock(Snack snack) {
        int qty = snack.getQuantity() != null ? snack.getQuantity() : 0;
        snack.setAvailabilityStatus(qty <= 0 ? "OUT_OF_STOCK" : "AVAILABLE");
    }

    public Snack findSnackById(Integer id) {
        Snack snack = snackRepository.findSnackById(id);
        if (snack == null) {
            throw new ApiException("Snack not found");
        }
        return snack;
    }

    public void reduceStock(Integer snackId, int quantity) {
        Snack snack = findSnackById(snackId);
        if (snack.getQuantity() < quantity) {
            throw new ApiException("Not enough snack stock.");
        }
        snack.setQuantity(snack.getQuantity() - quantity);
        if (snack.getQuantity() <= 0) {
            snack.setQuantity(0);
            snack.setAvailabilityStatus("OUT_OF_STOCK");
        }
        snackRepository.save(snack);
    }

    public void restoreStock(Integer snackId, int quantity) {
        Snack snack = findSnackById(snackId);
        snack.setQuantity(snack.getQuantity() + quantity);
        if (snack.getQuantity() > 0) {
            snack.setAvailabilityStatus("AVAILABLE");
        }
        snackRepository.save(snack);
    }
}
