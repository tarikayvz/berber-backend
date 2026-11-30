package com.berberapp.service;

import java.util.Locale;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.LoginRequest;
import com.berberapp.dto.RegisterRequest;
import com.berberapp.dto.LoginResponse;
import com.berberapp.dto.IssuedRefreshToken;

import com.berberapp.entity.User;

import com.berberapp.repository.UserRepository;

import com.berberapp.security.CustomUserDetailsService;
import com.berberapp.security.JwtService;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.UnauthorizedException;

@Service
public class AuthService {

    private AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final CustomUserDetailsService
            customUserDetailsService;

    private final RefreshTokenService
            refreshTokenService;

    private final JwtService jwtService;

    private final Clock clock;

    private final long accessTokenExpiration;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            CustomUserDetailsService customUserDetailsService,
            RefreshTokenService refreshTokenService,
            JwtService jwtService,
            Clock clock,
            @Value("${jwt.expiration}")
            long accessTokenExpiration) {

        this.userRepository = userRepository;

        this.passwordEncoder = passwordEncoder;

        this.customUserDetailsService =
                customUserDetailsService;

        this.refreshTokenService =
                refreshTokenService;

        this.jwtService = jwtService;

        this.clock = clock;

        this.accessTokenExpiration =
                accessTokenExpiration;
    }

    // ==========================================
    // KULLANICI KAYIT
    // ==========================================

    @Transactional
    public User register(RegisterRequest request) {

        validateRegisterRequest(request);

        String email = request.getEmail()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {

            throw new ConflictException(
                "EMAIL_ALREADY_EXISTS",
                "Bu e-posta adresi zaten kullaniliyor");
        }

        User user = new User();

        user.setName(request.getName().trim());

        user.setEmail(email);

        user.setPassword(
            passwordEncoder.encode(
                request.getPassword()));

        user.setPhone(request.getPhone().trim());

        // Disaridan kayit olan kullanicilar
        // sadece CUSTOMER olabilir.

        user.setRole("CUSTOMER");

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        // tokenVersion varsayilan olarak 0.

        User saved = userRepository.saveAndFlush(user);
        if (auditLogService != null) {
            auditLogService.recordSuccess(saved.getId(), saved.getRole(),
                com.berberapp.enums.AuditAction.USER_REGISTERED, "USER", saved.getId(), "REGISTERED");
        }
        return saved;
    }

    // ==========================================
    // KAYIT BILGILERINI DOGRULA
    // ==========================================

    private void validateRegisterRequest(
            RegisterRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Kayit bilgileri zorunludur");
        }

        if (request.getName() == null
                || request.getName().isBlank()) {

            throw new BadRequestException(
                "NAME_REQUIRED",
                "Ad soyad zorunludur");
        }

        if (request.getName().trim().length() > 255) {

            throw new BadRequestException(
                "INVALID_NAME",
                "Ad soyad cok uzun");
        }

        if (request.getEmail() == null
                || request.getEmail().isBlank()) {

            throw new BadRequestException(
                "EMAIL_REQUIRED",
                "E-posta adresi zorunludur");
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (email.length() > 255
                || !email.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new BadRequestException(
                "INVALID_EMAIL",
                "Gecerli bir e-posta adresi giriniz");
        }

        if (request.getPassword() == null
                || request.getPassword().isBlank()) {

            throw new BadRequestException(
                "PASSWORD_REQUIRED",
                "Sifre zorunludur");
        }

        if (request.getPassword().length() < 8) {

            throw new BadRequestException(
                "PASSWORD_TOO_SHORT",
                "Sifre en az 8 karakter olmalidir");
        }

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw new BadRequestException(
                "PASSWORD_TOO_LONG",
                "Sifre UTF-8 olarak 72 bayti gecemez");
        }

        // TELEFON NUMARASI ZORUNLULUK KONTROLU

        if (request.getPhone() == null
                || request.getPhone().isBlank()) {

            throw new BadRequestException(
                "PHONE_REQUIRED",
                "Telefon numarasi zorunludur");
        }

        // TELEFON NUMARASI UZUNLUK KONTROLU

        if (request.getPhone().trim().length() > 30) {

            throw new BadRequestException(
                "INVALID_PHONE",
                "Telefon numarasi cok uzun");
        }
    }

    // ==========================================
    // LOGIN BILGILERINI DOGRULA
    // ==========================================

    private String validateLoginRequest(
            LoginRequest request) {

        if (request == null
                || request.getEmail() == null
                || request.getEmail().isBlank()
                || request.getPassword() == null
                || request.getPassword().isBlank()) {

            throw new BadRequestException(
                "LOGIN_FIELDS_REQUIRED",
                "E-posta ve sifre zorunludur");
        }

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw invalidCredentials();
        }

        String email = request.getEmail()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (email.length() > 255) {

            throw invalidCredentials();
        }

        return email;
    }

    // ==========================================
    // GECERSIZ GIRIS HATASI
    // ==========================================

    private UnauthorizedException invalidCredentials() {

        return new UnauthorizedException(
                "INVALID_CREDENTIALS",
                "E-posta veya sifre hatali");
    }

    // ==========================================
    // AKTIF KULLANICIYI YUKLE
    // ==========================================

    private User loadActiveUser(String email) {

        try {

            return customUserDetailsService
                    .loadActiveUser(email);

        } catch (UsernameNotFoundException exception) {

            throw invalidCredentials();
        }
    }

    // ==========================================
    // SIFRE DOGRULAMA
    // ==========================================

    private void validatePassword(
            LoginRequest request,
            User user) {

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw invalidCredentials();
        }
    }

    // ==========================================
    // MEVCUT KULLANICI GIRIS METODU
    // ==========================================

    @Transactional(readOnly = true)
    public User login(LoginRequest request) {

        String email =
                validateLoginRequest(request);

        User user = loadActiveUser(email);

        validatePassword(request, user);

        return user;
    }

    // ==========================================
    // ACCESS TOKEN + REFRESH TOKEN LOGIN
    // ==========================================

    @Transactional
    public LoginResponse loginWithTokens(
            LoginRequest request) {

        // 1. Login bilgilerini dogrula.

        String email =
                validateLoginRequest(request);

        // 2. Kullanici kaydini kilitle.
        //
        // Sifre degisikligi ve hesap guvenligi
        // islemleriyle yarismayi engelle.

        User lockedUser = userRepository
                .findByEmailForUpdate(email)
                .orElseThrow(
                    this::invalidCredentials
                );

        // 3. Hesap ve rol kontrollerini yap.
        //
        // EMPLOYEE ise calisan kaydi ve
        // calisan aktifligi de kontrol edilir.

        User activeUser = loadActiveUser(email);

        if (!lockedUser.getId().equals(
                activeUser.getId())) {

            throw invalidCredentials();
        }

        // 4. Kilitli kullanicinin sifresini dogrula.

        validatePassword(
            request,
            lockedUser
        );

        // 5. Dogrulanan token version degerini al.

        long authenticatedTokenVersion =
                lockedUser.getTokenVersion();

        // 6. Yeni refresh token oturumu olustur.
        //
        // Her login yeni bir token ailesi olusturur.

        IssuedRefreshToken issuedRefreshToken =
                refreshTokenService.issueInitialToken(
                    lockedUser.getId(),
                    authenticatedTokenVersion
                );

        // 7. JWT access token olustur.

        String accessToken =
                jwtService.generateToken(
                    lockedUser
                );

        // 8. Refresh token kalan suresini hesapla.

        long refreshExpiresIn = Math.max(
            0L,
            Duration.between(
                clock.instant(),
                issuedRefreshToken.getExpiresAt()
            ).getSeconds()
        );

        // 9. Login response olustur.
        //
        // passwordChangeRequired true olsa bile
        // kullanici giris yapabilir.
        //
        // Zorunlu sifre degisikligi kontrolu
        // JWT filtresinde uygulanmaya devam eder.

        if (auditLogService != null) {
            auditLogService.recordSuccess(lockedUser.getId(), lockedUser.getRole(),
                com.berberapp.enums.AuditAction.LOGIN_SUCCESS, "USER", lockedUser.getId(), "AUTHENTICATED");
        }
        return new LoginResponse(
            "Giris basarili",
            accessToken,
            issuedRefreshToken.getRawToken(),
            accessTokenExpiration / 1000L,
            refreshExpiresIn,
            lockedUser.getId(),
            lockedUser.getName(),
            lockedUser.getEmail(),
            lockedUser.getRole(),
            lockedUser.isPasswordChangeRequired()
        );
    }
}