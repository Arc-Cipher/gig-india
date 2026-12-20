-- GigIndia Seed Data
-- Seeds categories, users, seller/buyer profiles, gigs, packages, portfolio, file assets,
-- orders, payments, deliveries, revisions, reviews, chat, and notifications.
-- Passwords for all seeded users: password123 (BCrypt hash: $2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C)
--
-- All demo credentials use password123. These are development-only accounts.

-- 1. Categories
INSERT INTO categories (name, slug, created_at, updated_at) VALUES
                                                                ('Programming & Tech', 'programming-tech', now(), now()),
                                                                ('Graphics & Design', 'graphics-design', now(), now()),
                                                                ('Writing & Translation', 'writing-translation', now(), now()),
                                                                ('Video & Animation', 'video-animation', now(), now()),
                                                                ('Digital Marketing', 'digital-marketing', now(), now()),
                                                                ('Music & Audio', 'music-audio', now(), now()),
                                                                ('Business', 'business', now(), now()),
                                                                ('AI Services', 'ai-services', now(), now())
    ON CONFLICT (slug) DO NOTHING;

-- Sub-categories
INSERT INTO categories (name, slug, parent_id, created_at, updated_at)
SELECT 'Web Development', 'web-development', id, now(), now() FROM categories WHERE slug = 'programming-tech'
    ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (name, slug, parent_id, created_at, updated_at)
SELECT 'Mobile App Development', 'mobile-app-development', id, now(), now() FROM categories WHERE slug = 'programming-tech'
    ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (name, slug, parent_id, created_at, updated_at)
SELECT 'Logo & Brand Identity', 'logo-brand-identity', id, now(), now() FROM categories WHERE slug = 'graphics-design'
    ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (name, slug, parent_id, created_at, updated_at)
SELECT 'Content Writing', 'content-writing', id, now(), now() FROM categories WHERE slug = 'writing-translation'
    ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (name, slug, parent_id, created_at, updated_at)
SELECT 'Cloud & DevOps', 'cloud-devops', id, now(), now() FROM categories WHERE slug = 'programming-tech'
    ON CONFLICT (slug) DO NOTHING;


-- 2. Core users. Additional seller/client accounts are seeded in section 11.
-- FIX: `active` added to the column list and set true for every row — it's a
-- primitive boolean on the User entity, which Hibernate maps as NOT NULL at
-- the DDL level even though nothing in the entity says so explicitly. This
-- was the exact cause of the original error.
INSERT INTO users (id, email, password_hash, full_name, phone, role, avatar_url, active, created_at, updated_at) VALUES
                                                                                                                     (101, 'arjun.sharma@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Arjun Sharma', '+91 9876543210', 'FREELANCER', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150', true, now(), now()),
                                                                                                                     (102, 'priya.patel@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Priya Patel', '+91 9876543211', 'FREELANCER', 'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150', true, now(), now()),
                                                                                                                     (103, 'rohit.verma@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Rohit Verma', '+91 9876543212', 'FREELANCER', 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150', true, now(), now()),
                                                                                                                     (104, 'ananya.sen@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Ananya Sen', '+91 9876543213', 'FREELANCER', 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150', true, now(), now()),
                                                                                                                     (105, 'vikram.mehta@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Vikram Mehta', '+91 9876543214', 'FREELANCER', 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150', true, now(), now()),
                                                                                                                     (201, 'rahul.kapoor@techcorp.in', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Rahul Kapoor', '+91 9822011223', 'CLIENT', 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=150', true, now(), now()),
                                                                                                                     (202, 'sneha.reddy@growthpulse.io', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Sneha Reddy', '+91 9844055667', 'CLIENT', 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=150', true, now(), now()),
                                                                                                                     (301, 'admin@gigindia.in', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'System Admin', '+91 9999999999', 'ADMIN', null, true, now(), now())
    ON CONFLICT (email) DO NOTHING;


-- 3. Freelancer Profiles
INSERT INTO freelancer_profiles (id, user_id, headline, bio, city, state, avg_rating, completed_orders, created_at, updated_at) VALUES
                                                                                                                                    (101, 101, 'Senior Full-Stack Engineer | Spring Boot & React Specialist', '7+ years crafting scalable web applications, enterprise REST APIs, and modern frontend dashboards. Passionate about clean architecture and high test coverage.', 'Bengaluru', 'Karnataka', 4.95, 34, now(), now()),
                                                                                                                                    (102, 102, 'Principal UI/UX Designer & Brand Strategist', 'Award-winning designer crafting high-conversion design systems, SaaS interfaces, and memorable brand identities in Figma.', 'Mumbai', 'Maharashtra', 5.00, 48, now(), now()),
                                                                                                                                    (103, 103, 'Cross-Platform Mobile Developer | Flutter & React Native', 'Delivering production-grade iOS & Android applications with smooth 60fps animations, offline-first sync, and native module bridges.', 'Pune', 'Maharashtra', 4.88, 22, now(), now()),
                                                                                                                                    (104, 104, 'B2B Tech Writer & SEO Content Strategist', 'Transforming complex engineering concepts into high-ranking technical articles, API documentation, and growth copy.', 'Kolkata', 'West Bengal', 4.90, 19, now(), now()),
                                                                                                                                    (105, 105, 'Cloud & DevOps Architect | AWS, GCP & Kubernetes', 'Specializing in CI/CD pipeline automation, zero-downtime container deployments, Terraform IaC, and security hardening.', 'Hyderabad', 'Telangana', 5.00, 27, now(), now())
    ON CONFLICT (user_id) DO NOTHING;

-- Freelancer Skills
INSERT INTO freelancer_skills (profile_id, skill) VALUES
                                                      (101, 'Java'), (101, 'Spring Boot'), (101, 'React'), (101, 'TypeScript'), (101, 'PostgreSQL'),
                                                      (102, 'Figma'), (102, 'UI/UX Design'), (102, 'Design Systems'), (102, 'Brand Identity'), (102, 'Prototyping'),
                                                      (103, 'Flutter'), (103, 'Dart'), (103, 'React Native'), (103, 'iOS'), (103, 'Android'),
                                                      (104, 'Technical Writing'), (104, 'SEO Strategy'), (104, 'API Documentation'), (104, 'Content Marketing'),
                                                      (105, 'Docker'), (105, 'Kubernetes'), (105, 'AWS'), (105, 'Terraform'), (105, 'CI/CD Pipelines')
    ON CONFLICT DO NOTHING;

-- Freelancer Languages
INSERT INTO freelancer_languages (profile_id, language) VALUES
                                                            (101, 'English'), (101, 'Hindi'), (101, 'Kannada'),
                                                            (102, 'English'), (102, 'Hindi'), (102, 'Gujarati'),
                                                            (103, 'English'), (103, 'Hindi'), (103, 'Marathi'),
                                                            (104, 'English'), (104, 'Bengali'), (104, 'Hindi'),
                                                            (105, 'English'), (105, 'Telugu'), (105, 'Hindi')
    ON CONFLICT DO NOTHING;


-- 4. Gigs
INSERT INTO gigs (id, seller_id, category_id, title, description, status, thumbnail_url, avg_rating, review_count, created_at, updated_at) VALUES
                                                                                                                                               (1, 101, (SELECT id FROM categories WHERE slug = 'programming-tech' LIMIT 1),
    'I will build a high-performance Spring Boot REST API and React frontend',
    'Deliver production-grade full-stack solutions. Complete with JWT authentication, PostgreSQL relational schema, Redis caching, comprehensive unit tests, and responsive React frontend with TypeScript.',
    'ACTIVE',
    'https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=800',
    4.95, 24, now(), now()),

    (2, 102, (SELECT id FROM categories WHERE slug = 'graphics-design' LIMIT 1),
     'I will design a complete modern design system and UI/UX in Figma',
     'Transform your software product with a cohesive component library, auto-layout tokens, responsive mobile/desktop variants, and high-fidelity clickable interactive prototypes.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1581291518857-4e27b48ff24e?w=800',
     5.00, 31, now(), now()),

    (3, 103, (SELECT id FROM categories WHERE slug = 'programming-tech' LIMIT 1),
     'I will develop a cross-platform Flutter mobile app for iOS and Android',
     'End-to-end mobile app engineering using Flutter. State management with Riverpod/Bloc, offline database sync, push notifications, and App Store / Play Store deployment readiness.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1512941937669-90a1b58e7e9c?w=800',
     4.88, 18, now(), now()),

    (4, 105, (SELECT id FROM categories WHERE slug = 'programming-tech' LIMIT 1),
     'I will architect secure cloud infrastructure on AWS with Terraform & Docker',
     'Enterprise cloud infrastructure setup. Automated CI/CD with GitHub Actions, container orchestration with ECS/Kubernetes, RDS PostgreSQL multi-AZ setup, SSL certificates, and WAF security rules.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800',
     5.00, 16, now(), now()),

    (5, 104, (SELECT id FROM categories WHERE slug = 'writing-translation' LIMIT 1),
     'I will write SEO-optimized technical articles and developer documentation',
     'Authoritative engineering blogs, architecture breakdowns, and comprehensive API documentation that ranks on Google and engages developers.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800',
     4.90, 14, now(), now()),

    (6, 102, (SELECT id FROM categories WHERE slug = 'graphics-design' LIMIT 1),
     'I will craft a memorable minimalist logo and brand identity guidelines',
     'Includes vector logo marks, typography pairings, color palette specifications, stationery mockups, and a 20-page comprehensive Brand Style Guide PDF.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1626785774573-4b799315345d?w=800',
     4.92, 28, now(), now()),

    (7, 101, (SELECT id FROM categories WHERE slug = 'ai-services' LIMIT 1),
     'I will integrate OpenAI and Gemini LLM capabilities into your SaaS backend',
     'Build intelligent agents, automated semantic search with pgvector, document summarization pipelines, and structured JSON output streaming into your application.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1677442136019-21780ecad995?w=800',
     5.00, 9, now(), now()),

    (8, 104, (SELECT id FROM categories WHERE slug = 'digital-marketing' LIMIT 1),
     'I will execute full-funnel B2B SaaS growth marketing and landing page audits',
     'Comprehensive conversion rate optimization (CRO) audit, messaging teardowns, and actionable 90-day growth experiment sprint plan.',
     'ACTIVE',
     'https://images.unsplash.com/photo-1460925895917-afdab827c52f?w=800',
     4.85, 12, now(), now())
ON CONFLICT (id) DO NOTHING;


-- Gig Tags
INSERT INTO gig_tags (gig_id, tag) VALUES
                                       (1, 'SpringBoot'), (1, 'React'), (1, 'TypeScript'), (1, 'FullStack'), (1, 'REST API'),
                                       (2, 'Figma'), (2, 'UIUX'), (2, 'DesignSystem'), (2, 'ProductDesign'),
                                       (3, 'Flutter'), (3, 'MobileApp'), (3, 'Dart'), (3, 'CrossPlatform'),
                                       (4, 'AWS'), (4, 'Terraform'), (4, 'Docker'), (4, 'Kubernetes'), (4, 'DevOps'),
                                       (5, 'TechnicalWriting'), (5, 'SEO'), (5, 'Docs'), (5, 'B2B'),
                                       (6, 'LogoDesign'), (6, 'BrandIdentity'), (6, 'Minimalist'), (6, 'Guidelines'),
                                       (7, 'AI'), (7, 'Gemini'), (7, 'OpenAI'), (7, 'LLM'), (7, 'VectorSearch'),
                                       (8, 'Growth'), (8, 'Marketing'), (8, 'CRO'), (8, 'SaaS')
    ON CONFLICT DO NOTHING;


-- 5. Packages
INSERT INTO gig_packages (id, gig_id, tier, title, description, price_inr, delivery_days, revisions, created_at, updated_at) VALUES
                                                                                                                                 (11, 1, 'BASIC', 'Starter Endpoint', '1 Core REST API endpoint with unit tests and Swagger documentation.', 1499, 2, 1, now(), now()),
                                                                                                                                 (12, 1, 'STANDARD', 'Full API Module', 'Up to 5 CRUD endpoints, database migrations, JWT auth, and postman collection.', 4999, 4, 2, now(), now()),
                                                                                                                                 (13, 1, 'PREMIUM', 'Production Full-Stack', 'Complete Spring Boot backend + React TypeScript dashboard with live charts and deployment script.', 14999, 7, 3, now(), now()),

                                                                                                                                 (21, 2, 'BASIC', 'Key Screens Wireframes', '3 Core wireframes with typography rules and color palette in Figma.', 1999, 2, 2, now(), now()),
                                                                                                                                 (22, 2, 'STANDARD', 'Complete App Prototype', 'Up to 8 high-fidelity screens, responsive variants, and interactive prototype.', 5999, 5, 3, now(), now()),
                                                                                                                                 (23, 2, 'PREMIUM', 'Design System & App Suite', 'Full design system library with 40+ components, 15 app screens, and developer handover specs.', 12999, 8, 5, now(), now()),

                                                                                                                                 (31, 3, 'BASIC', 'Single Screen Flutter Feature', '1 polished Flutter UI screen with clean architecture and responsive layout.', 2499, 2, 1, now(), now()),
                                                                                                                                 (32, 3, 'STANDARD', 'Multi-Screen Flutter MVP', '3 to 5 screen Flutter mobile app with REST API integration and state management.', 7999, 5, 2, now(), now()),
                                                                                                                                 (33, 3, 'PREMIUM', 'Full Mobile App with Backend', 'Complete Flutter mobile app, local caching, push notifications, and app store deployment setup.', 18999, 10, 4, now(), now()),

                                                                                                                                 (41, 4, 'BASIC', 'Docker Containerization', 'Dockerfile optimization and docker-compose orchestration for multi-container apps.', 1999, 1, 1, now(), now()),
                                                                                                                                 (42, 4, 'STANDARD', 'Terraform AWS Setup', 'VPC, ECS/EKS cluster, RDS PostgreSQL, and S3 bucket setup with Terraform.', 6999, 3, 2, now(), now()),
                                                                                                                                 (43, 4, 'PREMIUM', 'Production Cloud DevOps', 'End-to-end CI/CD with automated testing, zero-downtime deployment, Grafana monitoring, and WAF.', 15999, 6, 3, now(), now()),

                                                                                                                                 (51, 5, 'BASIC', 'Technical Article', 'One researched technical article with a clear structure and source references.', 1499, 3, 1, now(), now()),
                                                                                                                                 (52, 5, 'STANDARD', 'Article and SEO Brief', 'A polished technical article with keyword research, metadata, and internal link suggestions.', 3999, 5, 2, now(), now()),
                                                                                                                                 (53, 5, 'PREMIUM', 'Documentation Suite', 'A set of technical articles or developer documentation reviewed for consistency and SEO.', 8999, 8, 3, now(), now()),

                                                                                                                                 (61, 6, 'BASIC', 'Logo Concept', 'A primary logo concept with a simple color palette and export-ready files.', 1999, 3, 2, now(), now()),
                                                                                                                                 (62, 6, 'STANDARD', 'Logo and Brand Kit', 'Logo variations, color and type selections, and social profile assets.', 4999, 5, 3, now(), now()),
                                                                                                                                 (63, 6, 'PREMIUM', 'Complete Brand Identity', 'A complete identity system with logo suite, guidelines, and stationery applications.', 10999, 8, 5, now(), now()),

                                                                                                                                 (71, 7, 'BASIC', 'Single AI Integration', 'One LLM API integration with a focused prompt and structured response handling.', 2999, 3, 1, now(), now()),
                                                                                                                                 (72, 7, 'STANDARD', 'AI Workflow', 'An integrated AI workflow with input validation, error handling, and usage documentation.', 7999, 6, 2, now(), now()),
                                                                                                                                 (73, 7, 'PREMIUM', 'Production AI Feature', 'A production-ready AI feature with evaluation hooks, observability, and deployment guidance.', 17999, 10, 3, now(), now()),

                                                                                                                                 (81, 8, 'BASIC', 'Marketing Audit', 'A focused audit of one landing page with prioritized conversion recommendations.', 2499, 3, 1, now(), now()),
                                                                                                                                 (82, 8, 'STANDARD', 'Growth Sprint Plan', 'A funnel review with messaging recommendations and a 30-day experiment plan.', 6999, 6, 2, now(), now()),
                                                                                                                                 (83, 8, 'PREMIUM', 'Full-Funnel Growth Strategy', 'A detailed channel and conversion strategy with a 90-day roadmap and measurement plan.', 14999, 10, 3, now(), now())
    ON CONFLICT DO NOTHING;


-- 6. Orders
INSERT INTO orders (id, gig_id, gig_package_id, client_id, freelancer_id, status, amount_inr, requirements, revisions_remaining, delivery_due_at, completed_at, created_at, updated_at) VALUES
                                                                                                                                                                                            (501, 1, 12, 201, 101, 'COMPLETED', 4999.00, 'Need a customer authentication module with phone number verification and JWT session tokens.', 2, now() - interval '5 days', now() - interval '2 days', now() - interval '8 days', now()),
                                                                                                                                                                                            (502, 2, 22, 201, 102, 'DELIVERED', 5999.00, 'Design our fintech merchant onboarding flow with KYC step-by-step validation.', 3, now() + interval '1 day', null, now() - interval '3 days', now()),
                                                                                                                                                                                            (503, 3, 31, 202, 103, 'IN_PROGRESS', 2499.00, 'Create an interactive analytics dashboard screen for our mobile reporting app.', 1, now() + interval '3 days', null, now() - interval '1 day', now()),
                                                                                                                                                                                            (504, 4, 41, 202, 105, 'PLACED', 1999.00, 'Containerize our Spring Boot and Postgres app with clean multi-stage docker builds.', 1, now() + interval '2 days', null, now(), now())
    ON CONFLICT (id) DO NOTHING;


-- 7. Deliveries
INSERT INTO deliveries (id, order_id, message, file_url, created_at, updated_at) VALUES
                                                                                     (601, 501, 'Completed auth module with test suite passing at 94% coverage. Zip attached.', 'https://github.com/gigindia/sample-delivery/releases/download/v1.0.0/auth-module.zip', now() - interval '2 days', now() - interval '2 days'),
                                                                                     (602, 502, 'Fintech onboarding Figma prototype ready for your review: https://figma.com/@gigindia/fintech-kyc', null, now() - interval '4 hours', now() - interval '4 hours')
    ON CONFLICT (id) DO NOTHING;


-- 8. Reviews
INSERT INTO reviews (id, order_id, gig_id, reviewer_id, rating, comment, created_at, updated_at) VALUES
    (701, 501, 1, 201, 5, 'Arjun delivered clean, exceptionally well-documented Spring Boot code ahead of the schedule. Highly recommended for any serious backend project.', now() - interval '2 days', now() - interval '2 days')
    ON CONFLICT (id) DO NOTHING;


-- 9. Chat Messages
INSERT INTO chat_messages (id, order_id, sender_id, content, created_at, updated_at) VALUES
                                                                                         (801, 501, 201, 'Hi Arjun, excited to collaborate on this authentication module!', now() - interval '8 days', now() - interval '8 days'),
                                                                                         (802, 501, 101, 'Thanks Rahul! I have reviewed your requirements. Starting implementation now.', now() - interval '8 days', now() - interval '8 days'),
                                                                                         (803, 501, 101, 'Module implementation is complete. Running integration tests and packaging.', now() - interval '3 days', now() - interval '3 days'),
                                                                                         (804, 502, 201, 'Hi Priya, please make sure the KYC progress bar is clearly visible on mobile.', now() - interval '3 days', now() - interval '3 days'),
                                                                                         (805, 502, 102, 'Understood Rahul! Added responsive state variants for both iOS and Android.', now() - interval '4 hours', now() - interval '4 hours')
    ON CONFLICT (id) DO NOTHING;


-- 10. Notifications
INSERT INTO notifications (id, user_id, type, title, body, link, is_read, created_at, updated_at) VALUES
                                                                                                      (901, 101, 'ORDER', 'Order Delivered & Completed', 'Client Rahul Kapoor approved the delivery for Order #501', '/orders/501', true, now() - interval '2 days', now() - interval '2 days'),
                                                                                                      (902, 101, 'REVIEW', 'New 5-Star Review Received', 'Rahul Kapoor gave you 5 stars: "Arjun delivered clean..."', '/gigs/1', false, now() - interval '2 days', now() - interval '2 days'),
                                                                                                      (903, 201, 'ORDER', 'Delivery Submitted', 'Priya Patel submitted a delivery for Order #502', '/orders/502', false, now() - interval '4 hours', now() - interval '4 hours'),
                                                                                                      (904, 103, 'ORDER', 'New Order Placed', 'Sneha Reddy placed Order #503 for Flutter UI', '/orders/503', false, now() - interval '1 day', now() - interval '1 day')
    ON CONFLICT (id) DO NOTHING;


-- 11. Extended marketplace dataset. IDs are fixed so this script is repeatable.

INSERT INTO users (id, email, password_hash, full_name, phone, role, avatar_url, active, created_at, updated_at) VALUES
    (106, 'meera.iyer@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Meera Iyer', '+91 9876543215', 'FREELANCER', null, true, now(), now()),
    (107, 'kabir.khanna@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Kabir Khanna', '+91 9876543216', 'FREELANCER', null, true, now(), now()),
    (108, 'aisha.thomas@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Aisha Thomas', '+91 9876543217', 'FREELANCER', null, true, now(), now()),
    (109, 'dev.malhotra@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Dev Malhotra', '+91 9876543218', 'FREELANCER', null, true, now(), now()),
    (110, 'nisha.banerjee@example.com', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Nisha Banerjee', '+91 9876543219', 'FREELANCER', null, true, now(), now()),
    (203, 'avni.desai@northstar.in', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Avni Desai', '+91 9822011225', 'CLIENT', null, true, now(), now()),
    (204, 'karan.shah@brightlabs.in', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Karan Shah', '+91 9822011226', 'CLIENT', null, true, now(), now()),
    (205, 'mira.joseph@fieldnote.in', '$2a$10$SAf6MhGmOPncWgVFXffn1O/whfudSk4AMmSJjxaW/M3haLymvoN9C', 'Mira Joseph', '+91 9822011227', 'CLIENT', null, true, now(), now())
ON CONFLICT (email) DO NOTHING;

INSERT INTO freelancer_profiles (id, user_id, headline, bio, city, state, avg_rating, completed_orders, created_at, updated_at) VALUES
    (106, 106, 'Product Engineer | APIs and Integrations', 'I build dependable web APIs, third-party integrations, and internal tools with clear handover notes.', 'Chennai', 'Tamil Nadu', 0.00, 0, now(), now()),
    (107, 107, 'Technical Writer | Developer Education', 'I turn complex product and engineering topics into clear guides, launch content, and documentation.', 'New Delhi', 'Delhi', 0.00, 0, now(), now()),
    (108, 108, 'Motion Designer | Product Video', 'I create concise product explainers, launch edits, and motion systems for digital products.', 'Kochi', 'Kerala', 0.00, 0, now(), now()),
    (109, 109, 'Growth Marketer | Analytics and Acquisition', 'I help early teams plan measurable acquisition experiments and improve existing funnels.', 'Jaipur', 'Rajasthan', 0.00, 0, now(), now()),
    (110, 110, 'Brand Designer | Visual Systems', 'I shape practical identities and production-ready design systems for growing companies.', 'Ahmedabad', 'Gujarat', 5.00, 1, now(), now())
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO freelancer_skills (profile_id, skill) VALUES
    (106, 'Node.js'), (106, 'REST APIs'), (106, 'PostgreSQL'), (106, 'Docker'),
    (107, 'Technical Writing'), (107, 'Developer Docs'), (107, 'SEO'),
    (108, 'Motion Design'), (108, 'After Effects'), (108, 'Video Editing'),
    (109, 'Growth Marketing'), (109, 'Analytics'), (109, 'CRO'),
    (110, 'Brand Identity'), (110, 'Figma'), (110, 'Design Systems')
ON CONFLICT DO NOTHING;

INSERT INTO freelancer_languages (profile_id, language) VALUES
    (106, 'English'), (106, 'Tamil'), (106, 'Hindi'),
    (107, 'English'), (107, 'Hindi'),
    (108, 'English'), (108, 'Malayalam'),
    (109, 'English'), (109, 'Hindi'),
    (110, 'English'), (110, 'Bengali'), (110, 'Gujarati')
ON CONFLICT DO NOTHING;

INSERT INTO buyer_profiles (id, user_id, company_name, industry, website, description, city, state, country, gst_number, created_at, updated_at) VALUES
    (1201, 201, 'TechCorp', 'Software', 'https://techcorp.in', 'Product engineering and platform modernization team.', 'Mumbai', 'Maharashtra', 'India', null, now(), now()),
    (1202, 202, 'GrowthPulse', 'Digital Products', 'https://growthpulse.io', 'Building customer-focused digital products and campaigns.', 'Hyderabad', 'Telangana', 'India', null, now(), now()),
    (1203, 203, 'Northstar Labs', 'Healthcare Technology', 'https://northstar.in', 'A small product team improving access to care.', 'Pune', 'Maharashtra', 'India', null, now(), now()),
    (1204, 204, 'BrightLabs', 'Education', 'https://brightlabs.in', 'Learning tools for independent educators and teams.', 'Bengaluru', 'Karnataka', 'India', null, now(), now()),
    (1205, 205, 'Fieldnote', 'Climate Research', 'https://fieldnote.in', 'Research and storytelling for climate-focused organizations.', 'Kochi', 'Kerala', 'India', null, now(), now())
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO gigs (id, seller_id, category_id, title, description, status, thumbnail_url, avg_rating, review_count, created_at, updated_at) VALUES
    (10, 106, (SELECT id FROM categories WHERE slug = 'programming-tech' LIMIT 1), 'I will build a secure Node.js API integration for your product', 'Connect your application to an external API with validation, useful error handling, and clear setup documentation.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (11, 106, (SELECT id FROM categories WHERE slug = 'mobile-app-development' LIMIT 1), 'I will connect your mobile app to a reliable backend service', 'Implement authenticated API requests, structured responses, and practical loading and error states for your app.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (12, 107, (SELECT id FROM categories WHERE slug = 'writing-translation' LIMIT 1), 'I will write clear product documentation for your software', 'Create onboarding guides, feature documentation, and concise release notes based on your existing product materials.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (13, 108, (SELECT id FROM categories WHERE slug = 'video-animation' LIMIT 1), 'I will edit a concise launch video for your digital product', 'Turn supplied footage and product captures into a polished short launch edit with captions and platform-ready exports.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (14, 109, (SELECT id FROM categories WHERE slug = 'digital-marketing' LIMIT 1), 'I will audit your acquisition funnel and map measurable experiments', 'Review your current funnel and deliver prioritized experiments with clear success measures and implementation notes.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (15, 110, (SELECT id FROM categories WHERE slug = 'graphics-design' LIMIT 1), 'I will create a practical visual identity for your new product', 'Build a cohesive identity direction with logo variants, type and color guidance, and export-ready brand assets.', 'ACTIVE', null, 5.00, 1, now(), now()),
    (16, 109, (SELECT id FROM categories WHERE slug = 'ai-services' LIMIT 1), 'I will prototype an AI assistant workflow for your support team', 'Map a focused AI workflow with prompt design, response formats, failure paths, and an integration handoff.', 'ACTIVE', null, 0.00, 0, now(), now()),
    (17, 108, (SELECT id FROM categories WHERE slug = 'business' LIMIT 1), 'I will prepare a clear product demo and presentation edit', 'Edit supplied recordings and slides into a concise demo for stakeholder reviews, onboarding, or a product launch.', 'ACTIVE', null, 0.00, 0, now(), now())
ON CONFLICT (id) DO NOTHING;

INSERT INTO gig_tags (gig_id, tag) VALUES
    (10, 'NodeJS'), (10, 'Integration'), (10, 'API'),
    (11, 'Mobile'), (11, 'API'), (11, 'Backend'),
    (12, 'Documentation'), (12, 'ProductWriting'), (12, 'Guides'),
    (13, 'VideoEditing'), (13, 'ProductLaunch'), (13, 'Motion'),
    (14, 'Growth'), (14, 'Analytics'), (14, 'Experiments'),
    (15, 'BrandIdentity'), (15, 'LogoDesign'), (15, 'VisualSystem'),
    (16, 'AI'), (16, 'Support'), (16, 'Workflow'),
    (17, 'ProductDemo'), (17, 'Editing'), (17, 'Presentation')
ON CONFLICT DO NOTHING;

INSERT INTO gig_packages (id, gig_id, tier, title, description, price_inr, delivery_days, revisions, created_at, updated_at) VALUES
    (1001, 10, 'BASIC', 'Single API connection', 'One endpoint integration with request validation and a short setup note.', 2400, 3, 1, now(), now()),
    (1002, 10, 'STANDARD', 'Integration with tests', 'Up to three API operations with validation, tests, and error handling.', 6400, 6, 2, now(), now()),
    (1003, 10, 'PREMIUM', 'Production integration', 'A documented integration module with tests and deployment guidance.', 12800, 10, 3, now(), now()),
    (1004, 11, 'BASIC', 'Connect one app flow', 'Wire one mobile app flow to an existing backend endpoint.', 1800, 3, 1, now(), now()),
    (1005, 11, 'STANDARD', 'Authenticated app flow', 'Connect up to three screens with authentication and loading/error states.', 4500, 6, 2, now(), now()),
    (1006, 11, 'PREMIUM', 'Mobile API foundation', 'A reusable API layer with typed models and integration notes.', 9200, 10, 3, now(), now()),
    (1007, 12, 'BASIC', 'One product guide', 'A concise guide for one feature or onboarding flow.', 1600, 3, 1, now(), now()),
    (1008, 12, 'STANDARD', 'Documentation set', 'Up to five coordinated product guides with a shared structure.', 5200, 6, 2, now(), now()),
    (1009, 12, 'PREMIUM', 'Documentation system', 'A documentation outline, core guide set, and editorial handoff.', 10400, 10, 3, now(), now()),
    (1010, 13, 'BASIC', 'Short product edit', 'Edit one short product clip with supplied footage and captions.', 3200, 4, 1, now(), now()),
    (1011, 13, 'STANDARD', 'Launch video', 'A polished launch edit with title cards, captions, and two aspect ratios.', 7800, 7, 2, now(), now()),
    (1012, 13, 'PREMIUM', 'Launch video package', 'A primary edit plus cutdowns and platform-ready exports.', 14800, 12, 3, now(), now()),
    (1013, 14, 'BASIC', 'Funnel review', 'Review one acquisition funnel and list prioritized friction points.', 2100, 3, 1, now(), now()),
    (1014, 14, 'STANDARD', 'Experiment plan', 'A funnel review with a prioritized set of measurable experiments.', 5800, 6, 2, now(), now()),
    (1015, 14, 'PREMIUM', 'Growth sprint blueprint', 'A complete sprint plan with hypotheses, metrics, and review cadence.', 11600, 9, 3, now(), now()),
    (1016, 15, 'BASIC', 'Identity direction', 'A logo direction with foundational type and color recommendations.', 2600, 4, 2, now(), now()),
    (1017, 15, 'STANDARD', 'Visual identity kit', 'Logo variants, color and type guidance, and social-ready exports.', 7000, 7, 3, now(), now()),
    (1018, 15, 'PREMIUM', 'Brand system', 'A complete identity system with practical usage notes and handoff assets.', 13900, 12, 5, now(), now()),
    (1019, 16, 'BASIC', 'AI workflow outline', 'A scoped assistant flow with prompt and response format recommendations.', 3000, 4, 1, now(), now()),
    (1020, 16, 'STANDARD', 'Working AI prototype', 'A focused prototype with input validation and documented failure behavior.', 7600, 7, 2, now(), now()),
    (1021, 16, 'PREMIUM', 'AI feature handoff', 'A prototype plan, integration guidance, and evaluation checklist.', 14500, 12, 3, now(), now()),
    (1022, 17, 'BASIC', 'Demo cleanup', 'Tight edit of one supplied product demo with clear pacing.', 1900, 3, 1, now(), now()),
    (1023, 17, 'STANDARD', 'Presentation-ready demo', 'A structured demo edit with captions and clean transitions.', 4800, 6, 2, now(), now()),
    (1024, 17, 'PREMIUM', 'Demo and cutdown set', 'A presentation edit plus short cutdowns for internal sharing.', 9800, 9, 3, now(), now())
ON CONFLICT DO NOTHING;

INSERT INTO orders (id, gig_id, gig_package_id, client_id, freelancer_id, status, amount_inr, requirements, revisions_remaining, delivery_due_at, completed_at, created_at, updated_at) VALUES
    (520, 10, 1002, 203, 106, 'PENDING_PAYMENT', 6400.00, 'Connect the scheduling API to our existing account settings flow.', 2, now() + interval '6 days', null, now(), now()),
    (521, 11, 1004, 204, 106, 'PLACED', 1800.00, 'Connect the sign-in screen to our existing authentication endpoint.', 1, now() + interval '3 days', null, now() - interval '1 day', now()),
    (522, 12, 1008, 205, 107, 'IN_PROGRESS', 5200.00, 'Prepare a getting-started guide for our new analytics workspace.', 2, now() + interval '4 days', null, now() - interval '2 days', now()),
    (523, 13, 1012, 203, 108, 'DELIVERED', 14800.00, 'Edit the launch video from the supplied product captures and narration.', 3, now() + interval '1 day', null, now() - interval '5 days', now()),
    (524, 14, 1013, 204, 109, 'REVISION', 2100.00, 'Review the onboarding funnel for our new learning product.', 1, now() + interval '2 days', null, now() - interval '4 days', now()),
    (525, 15, 1017, 205, 110, 'COMPLETED', 7000.00, 'Create a clear identity kit for our climate research project.', 3, now() - interval '1 day', now() - interval '1 day', now() - interval '8 days', now())
ON CONFLICT (id) DO NOTHING;

INSERT INTO payments (id, order_id, razorpay_order_id, razorpay_payment_id, razorpay_signature, amount_inr, currency, status, escrow_status, created_at, updated_at) VALUES
    (1501, 521, 'seed_razorpay_order_521', 'seed_razorpay_payment_521', 'seed_signature_521', 1800.00, 'INR', 'PAID', 'HELD', now(), now()),
    (1502, 522, 'seed_razorpay_order_522', 'seed_razorpay_payment_522', 'seed_signature_522', 5200.00, 'INR', 'PAID', 'HELD', now(), now()),
    (1503, 523, 'seed_razorpay_order_523', 'seed_razorpay_payment_523', 'seed_signature_523', 14800.00, 'INR', 'PAID', 'HELD', now(), now()),
    (1504, 524, 'seed_razorpay_order_524', 'seed_razorpay_payment_524', 'seed_signature_524', 2100.00, 'INR', 'PAID', 'HELD', now(), now()),
    (1505, 525, 'seed_razorpay_order_525', 'seed_razorpay_payment_525', 'seed_signature_525', 7000.00, 'INR', 'PAID', 'RELEASED', now() - interval '1 day', now())
ON CONFLICT DO NOTHING;

INSERT INTO deliveries (id, order_id, message, file_url, created_at, updated_at) VALUES
    (1601, 523, 'The launch edit is ready with captions and two export ratios. Please review the final pacing.', 'https://example.com/deliverables/launch-video-preview', now(), now()),
    (1602, 524, 'The funnel review is ready. I have included the current drop-off points and suggested next steps.', null, now() - interval '1 day', now() - interval '1 day'),
    (1603, 525, 'The identity kit is complete. Logo exports and the usage notes are included in the final handoff.', null, now() - interval '1 day', now() - interval '1 day')
ON CONFLICT (id) DO NOTHING;

INSERT INTO revision_requests (id, order_id, message, created_at, updated_at) VALUES
    (1801, 524, 'Please separate the mobile onboarding funnel from the desktop flow and add a metric for each step.', now(), now())
ON CONFLICT (id) DO NOTHING;

INSERT INTO reviews (id, order_id, gig_id, reviewer_id, rating, comment, created_at, updated_at) VALUES
    (1701, 525, 15, 205, 5, 'The identity kit is consistent, easy to use, and arrived with clear handoff notes.', now() - interval '1 day', now() - interval '1 day')
ON CONFLICT DO NOTHING;

INSERT INTO chat_messages (id, order_id, sender_id, content, created_at, updated_at) VALUES
    (1901, 521, 204, 'The sign-in screen is ready for your review. I have added the copy and endpoint details.', now() - interval '1 day', now() - interval '1 day'),
    (1902, 521, 106, 'Thanks, I have started the integration and will send a test build shortly.', now() - interval '20 hours', now() - interval '20 hours'),
    (1903, 524, 204, 'Could you split the funnel notes by device type in the revision?', now(), now()),
    (1904, 525, 205, 'The new identity is a good fit for the project. Thank you for the clear handoff.', now() - interval '1 day', now() - interval '1 day')
ON CONFLICT DO NOTHING;

INSERT INTO notifications (id, user_id, type, title, body, link, is_read, created_at, updated_at) VALUES
    (2001, 106, 'ORDER', 'New order is ready', 'A client placed an order for your mobile API integration.', '/orders/521', false, now() - interval '1 day', now()),
    (2002, 204, 'MESSAGE', 'New message from Meera Iyer', 'Thanks, I have started the integration and will send a test build shortly.', '/orders/521', false, now() - interval '20 hours', now()),
    (2003, 109, 'ORDER', 'Revision requested', 'Karan Shah requested a revision to the acquisition funnel review.', '/orders/524', false, now(), now()),
    (2004, 110, 'REVIEW', 'A new review was posted', 'Mira Joseph left a 5-star review on your visual identity service.', '/gigs/15', false, now() - interval '1 day', now())
ON CONFLICT DO NOTHING;

INSERT INTO portfolio_items (id, profile_id, title, description, image_url, project_url, created_at, updated_at) VALUES
    (1301, 106, 'API Integration Map', 'A clear integration map and implementation notes for a multi-service product.', '/api/files/1421/content', null, now(), now()),
    (1302, 107, 'Analytics Onboarding Guide', 'A concise guide for teams adopting a new analytics workspace.', '/api/files/1422/content', null, now(), now()),
    (1303, 108, 'Product Launch Motion Board', 'Storyboard frames and motion direction for a short product launch video.', '/api/files/1423/content', null, now(), now()),
    (1304, 109, 'Acquisition Experiment Board', 'A prioritized experiment board with funnel metrics and review cadence.', '/api/files/1424/content', null, now(), now()),
    (1305, 110, 'Fieldnote Identity Kit', 'A practical identity system with accessible color and typography guidance.', '/api/files/1425/content', null, now(), now())
ON CONFLICT (id) DO NOTHING;

WITH assets (id, owner_user_id, gig_id, category, file_name, label, background, foreground) AS (VALUES
    (1411, 106, null::bigint, 'AVATAR', 'meera-iyer.svg', 'Meera Iyer', '#e9f1e8', '#26734b'),
    (1412, 107, null::bigint, 'AVATAR', 'kabir-khanna.svg', 'Kabir Khanna', '#eef0fa', '#4d5d98'),
    (1413, 108, null::bigint, 'AVATAR', 'aisha-thomas.svg', 'Aisha Thomas', '#faeee7', '#a85839'),
    (1414, 109, null::bigint, 'AVATAR', 'dev-malhotra.svg', 'Dev Malhotra', '#f8f0d9', '#896b1d'),
    (1415, 110, null::bigint, 'AVATAR', 'nisha-banerjee.svg', 'Nisha Banerjee', '#f2e9f1', '#755778'),
    (1401, null::bigint, 10, 'GIG_IMAGE', 'api-integration.svg', 'API Integration', '#e6efe7', '#226b46'),
    (1402, null::bigint, 11, 'GIG_IMAGE', 'mobile-backend.svg', 'Mobile Backend', '#e8edf8', '#425c91'),
    (1403, null::bigint, 12, 'GIG_IMAGE', 'product-docs.svg', 'Product Documentation', '#f5eee0', '#846329'),
    (1404, null::bigint, 13, 'GIG_IMAGE', 'launch-video.svg', 'Launch Video', '#f5e9e2', '#9b5438'),
    (1405, null::bigint, 14, 'GIG_IMAGE', 'growth-funnel.svg', 'Growth Funnel', '#e6f0ed', '#287366'),
    (1406, null::bigint, 15, 'GIG_IMAGE', 'brand-identity.svg', 'Brand Identity', '#f0e9f3', '#78517b'),
    (1407, null::bigint, 16, 'GIG_IMAGE', 'ai-workflow.svg', 'AI Workflow', '#e9edf7', '#4e6194'),
    (1408, null::bigint, 17, 'GIG_IMAGE', 'product-demo.svg', 'Product Demo', '#f7eee0', '#a36b2d'),
    (1421, 106, null::bigint, 'PORTFOLIO_IMAGE', 'meera-work-sample.svg', 'API Integration Map', '#e6efe7', '#226b46'),
    (1422, 107, null::bigint, 'PORTFOLIO_IMAGE', 'kabir-work-sample.svg', 'Analytics Onboarding Guide', '#f5eee0', '#846329'),
    (1423, 108, null::bigint, 'PORTFOLIO_IMAGE', 'aisha-work-sample.svg', 'Product Launch Motion Board', '#f5e9e2', '#9b5438'),
    (1424, 109, null::bigint, 'PORTFOLIO_IMAGE', 'dev-work-sample.svg', 'Acquisition Experiment Board', '#e6f0ed', '#287366'),
    (1425, 110, null::bigint, 'PORTFOLIO_IMAGE', 'nisha-work-sample.svg', 'Fieldnote Identity Kit', '#f0e9f3', '#78517b')
)
INSERT INTO file_assets (id, owner_user_id, gig_id, category, file_name, content_type, data, size_bytes, created_at, updated_at)
SELECT assets.id, assets.owner_user_id, assets.gig_id, assets.category, assets.file_name, 'image/svg+xml',
       lo_from_bytea(0, convert_to(format(
           '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 800"><rect width="1200" height="800" fill="%s"/><path d="M0 610 390 240l250 250 190-190 370 370v130H0z" fill="%s" opacity=".18"/><circle cx="980" cy="170" r="110" fill="%s" opacity=".18"/><text x="80" y="650" font-family="Arial,sans-serif" font-size="54" font-weight="700" fill="%s">%s</text></svg>',
           assets.background, assets.foreground, assets.foreground, assets.foreground, assets.label), 'UTF8')),
       octet_length(convert_to(format(
           '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 800"><rect width="1200" height="800" fill="%s"/><path d="M0 610 390 240l250 250 190-190 370 370v130H0z" fill="%s" opacity=".18"/><circle cx="980" cy="170" r="110" fill="%s" opacity=".18"/><text x="80" y="650" font-family="Arial,sans-serif" font-size="54" font-weight="700" fill="%s">%s</text></svg>',
           assets.background, assets.foreground, assets.foreground, assets.foreground, assets.label), 'UTF8')),
       now(), now()
FROM assets
WHERE NOT EXISTS (SELECT 1 FROM file_assets existing WHERE existing.id = assets.id)
ON CONFLICT (id) DO NOTHING;

UPDATE gigs SET thumbnail_url = '/api/files/1401/content' WHERE id = 10 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1402/content' WHERE id = 11 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1403/content' WHERE id = 12 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1404/content' WHERE id = 13 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1405/content' WHERE id = 14 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1406/content' WHERE id = 15 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1407/content' WHERE id = 16 AND thumbnail_url IS NULL;
UPDATE gigs SET thumbnail_url = '/api/files/1408/content' WHERE id = 17 AND thumbnail_url IS NULL;

-- 12. Fast-forward every identity sequence past the hardcoded seed ids.
-- Without this, the app's own inserts (e.g. a real signup) will eventually
-- reuse one of these ids and fail with a duplicate-key error the first time
-- Postgres's internal counter catches up to 101, 501, 901, etc.
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('freelancer_profiles', 'id'), (SELECT MAX(id) FROM freelancer_profiles));
SELECT setval(pg_get_serial_sequence('gigs', 'id'), (SELECT MAX(id) FROM gigs));
SELECT setval(pg_get_serial_sequence('gig_packages', 'id'), (SELECT MAX(id) FROM gig_packages));
SELECT setval(pg_get_serial_sequence('orders', 'id'), (SELECT MAX(id) FROM orders));
SELECT setval(pg_get_serial_sequence('deliveries', 'id'), (SELECT MAX(id) FROM deliveries));
SELECT setval(pg_get_serial_sequence('reviews', 'id'), (SELECT MAX(id) FROM reviews));
SELECT setval(pg_get_serial_sequence('chat_messages', 'id'), (SELECT MAX(id) FROM chat_messages));
SELECT setval(pg_get_serial_sequence('notifications', 'id'), (SELECT MAX(id) FROM notifications));
SELECT setval(pg_get_serial_sequence('categories', 'id'), (SELECT MAX(id) FROM categories));
SELECT setval(pg_get_serial_sequence('buyer_profiles', 'id'), (SELECT MAX(id) FROM buyer_profiles));
SELECT setval(pg_get_serial_sequence('portfolio_items', 'id'), (SELECT MAX(id) FROM portfolio_items));
SELECT setval(pg_get_serial_sequence('file_assets', 'id'), (SELECT MAX(id) FROM file_assets));
SELECT setval(pg_get_serial_sequence('payments', 'id'), (SELECT MAX(id) FROM payments));
SELECT setval(pg_get_serial_sequence('revision_requests', 'id'), (SELECT MAX(id) FROM revision_requests));