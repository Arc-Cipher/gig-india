package com.gigindia.app.files.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.files.controller.FileAssetController;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.dto.FileAssetResponse;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.repository.GigRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.repository.OrderRepository;
import com.gigindia.app.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileAssetServiceValidationTest {

    @Mock
    private FileAssetRepository fileAssetRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private GigRepository gigRepository;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private FileAssetService fileAssetService;

    private static final byte[] PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };
    private static final byte[] PDF_BYTES = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP_BYTES = new byte[]{0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};

    private User user(long id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void acceptsValidPngImage() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
        when(fileAssetRepository.countByOwnerUserIdAndCategory(1L, FileCategory.PORTFOLIO_IMAGE)).thenReturn(0L);
        when(fileAssetRepository.save(any(FileAsset.class))).thenAnswer(inv -> {
            FileAsset a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 100L);
            return a;
        });

        MockMultipartFile file = new MockMultipartFile("file", "../evil\"photo.png", "image/png", PNG_BYTES);
        FileAssetResponse response = fileAssetService.uploadUserFile(1L, FileCategory.PORTFOLIO_IMAGE, file);

        assertEquals("image/png", response.getContentType());
        assertEquals("evil_photo.png", response.getFileName());
    }

    @Test
    void rejectsSvgOrHtmlDisguisedAsPng() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));

        byte[] svgBytes = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>"
                .getBytes(StandardCharsets.UTF_8);
        MockMultipartFile spoofed = new MockMultipartFile("file", "avatar.png", "image/png", svgBytes);

        assertThrows(BadRequestException.class,
                () -> fileAssetService.uploadUserFile(1L, FileCategory.AVATAR, spoofed));
    }

    @Test
    void rejectsPdfInImageCategoryAndAllowsInPortfolioDoc() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L)));
        MockMultipartFile pdfForAvatar = new MockMultipartFile("file", "resume.pdf", "application/pdf", PDF_BYTES);

        assertThrows(BadRequestException.class,
                () -> fileAssetService.uploadUserFile(1L, FileCategory.AVATAR, pdfForAvatar));

        when(fileAssetRepository.countByOwnerUserIdAndCategory(1L, FileCategory.PORTFOLIO_DOC)).thenReturn(0L);
        when(fileAssetRepository.save(any(FileAsset.class))).thenAnswer(inv -> {
            FileAsset a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 101L);
            return a;
        });

        FileAssetResponse docResponse = fileAssetService.uploadUserFile(1L, FileCategory.PORTFOLIO_DOC, pdfForAvatar);
        assertEquals("application/pdf", docResponse.getContentType());
    }

    @Test
    void acceptsZipForDeliveryAndRejectsOversizedFile() {
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 50L);
        order.setClient(user(1L));
        order.setFreelancer(user(2L));
        when(orderRepository.findById(50L)).thenReturn(Optional.of(order));
        when(fileAssetRepository.countByOrderIdAndCategory(50L, FileCategory.DELIVERY_FILE)).thenReturn(0L);
        when(fileAssetRepository.save(any(FileAsset.class))).thenAnswer(inv -> {
            FileAsset a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 102L);
            return a;
        });

        MockMultipartFile zip = new MockMultipartFile("file", "deliverable.zip", "application/zip", ZIP_BYTES);
        FileAssetResponse res = fileAssetService.uploadDeliveryFile(50L, 2L, zip);
        assertEquals("application/zip", res.getContentType());

        byte[] tooLarge = new byte[(5 * 1024 * 1024) + 1];
        System.arraycopy(PNG_BYTES, 0, tooLarge, 0, PNG_BYTES.length);
        MockMultipartFile oversized = new MockMultipartFile("file", "big.png", "image/png", tooLarge);
        assertThrows(BadRequestException.class,
                () -> fileAssetService.uploadDeliveryFile(50L, 2L, oversized));
    }

    @Test
    void controllerServesDocumentsAsAttachmentAndImagesInline() {
        FileAssetService mockService = mock(FileAssetService.class);
        FileAssetController controller = new FileAssetController(mockService);

        FileAsset doc = new FileAsset();
        doc.setCategory(FileCategory.PORTFOLIO_DOC);
        doc.setFileName("contract.pdf");
        doc.setContentType("application/pdf");
        doc.setData(PDF_BYTES);

        FileAsset img = new FileAsset();
        img.setCategory(FileCategory.GIG_IMAGE);
        img.setFileName("cover.png");
        img.setContentType("image/png");
        img.setData(PNG_BYTES);

        CustomUserDetails principal = new CustomUserDetails(user(1L));
        when(mockService.getAuthorizedById(10L, 1L)).thenReturn(doc);
        when(mockService.getAuthorizedById(11L, null)).thenReturn(img);

        ResponseEntity<byte[]> docRes = controller.content(principal, 10L);
        assertTrue(docRes.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).startsWith("attachment;"));
        assertEquals("nosniff", docRes.getHeaders().getFirst("X-Content-Type-Options"));

        ResponseEntity<byte[]> imgRes = controller.content(null, 11L);
        assertTrue(imgRes.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).startsWith("inline;"));
        assertEquals("nosniff", imgRes.getHeaders().getFirst("X-Content-Type-Options"));
    }
}
