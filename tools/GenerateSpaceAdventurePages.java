import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/**
 * Generates 20 original 2048x2048 pure black-on-white children's coloring pages
 * for the Space Adventure Pack in Coloring Art Studio, and verifies enclosed regions
 * against flood-fill leakage.
 */
public class GenerateSpaceAdventurePages {
    private static final int SIZE = 2048;
    private static final float STROKE_MAIN = 22f;
    private static final float STROKE_DETAIL = 16f;
    private static final Color INK = Color.BLACK;
    private static final Color PAPER = Color.WHITE;
    private static final String CATEGORY = "space_adventure";

    public static void main(String[] args) throws Exception {
        String outRoot = args.length > 0 ? args[0] : "app/src/main/assets/coloring_pages";
        String contactSheetPath = args.length > 1 ? args[1] : null;

        java.util.List<PageSpec> specs = java.util.List.of(
            new PageSpec("space_rocket", GenerateSpaceAdventurePages::drawSpaceRocket),
            new PageSpec("astronaut", GenerateSpaceAdventurePages::drawAstronaut),
            new PageSpec("cute_alien", GenerateSpaceAdventurePages::drawCuteAlien),
            new PageSpec("saturn", GenerateSpaceAdventurePages::drawSaturn),
            new PageSpec("earth_and_moon", GenerateSpaceAdventurePages::drawEarthAndMoon),
            new PageSpec("space_station", GenerateSpaceAdventurePages::drawSpaceStation),
            new PageSpec("space_rover", GenerateSpaceAdventurePages::drawSpaceRover),
            new PageSpec("satellite", GenerateSpaceAdventurePages::drawSatellite),
            new PageSpec("moon_landing", GenerateSpaceAdventurePages::drawMoonLanding),
            new PageSpec("alien_family", GenerateSpaceAdventurePages::drawAlienFamily),
            new PageSpec("galaxy", GenerateSpaceAdventurePages::drawGalaxy),
            new PageSpec("comet", GenerateSpaceAdventurePages::drawComet),
            new PageSpec("spaceship", GenerateSpaceAdventurePages::drawSpaceship),
            new PageSpec("space_robot", GenerateSpaceAdventurePages::drawSpaceRobot),
            new PageSpec("astronaut_on_moon", GenerateSpaceAdventurePages::drawAstronautOnMoon),
            new PageSpec("rocket_launch", GenerateSpaceAdventurePages::drawRocketLaunch),
            new PageSpec("ringed_planet", GenerateSpaceAdventurePages::drawRingedPlanet),
            new PageSpec("space_laboratory", GenerateSpaceAdventurePages::drawSpaceLaboratory),
            new PageSpec("alien_meeting", GenerateSpaceAdventurePages::drawAlienMeeting),
            new PageSpec("space_adventure_scene", GenerateSpaceAdventurePages::drawSpaceAdventureScene)
        );

        File dir = new File(outRoot, CATEGORY);
        dir.mkdirs();

        // Optional 5x4 contact sheet for visual QA
        BufferedImage sheet = null;
        Graphics2D sg = null;
        int cell = 360;
        if (contactSheetPath != null) {
            sheet = new BufferedImage(cell * 5, cell * 4, BufferedImage.TYPE_INT_RGB);
            sg = sheet.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            sg.setColor(Color.WHITE);
            sg.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        }

        int totalIssues = 0;
        for (int i = 0; i < specs.size(); i++) {
            PageSpec spec = specs.get(i);
            BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(PAPER);
            g.fillRect(0, 0, SIZE, SIZE);
            g.setColor(INK);
            g.setStroke(mainStroke());
            spec.drawer.accept(g);
            g.dispose();

            File outFile = new File(dir, spec.id + ".png");
            ImageIO.write(img, "png", outFile);

            int regions = verifyClosedRegions(img, CATEGORY + "/" + spec.id);
            if (regions < 4) totalIssues++;

            if (sg != null) {
                int col = i % 5;
                int row = i / 5;
                sg.drawImage(img, col * cell + 8, row * cell + 8, cell - 16, cell - 16, null);
                sg.setColor(new Color(180, 180, 180));
                sg.drawRect(col * cell + 8, row * cell + 8, cell - 16, cell - 16);
            }
        }

        if (sg != null) {
            sg.dispose();
            ImageIO.write(sheet, "png", new File(contactSheetPath));
            System.out.println("Wrote contact sheet: " + contactSheetPath);
        }

        System.out.println("Generated " + specs.size() + " Space Adventure coloring pages (2048x2048). Issues: " + totalIssues);
        if (totalIssues > 0) System.exit(1);
    }

    // ==================== Shared Drawing Helpers ====================

    private static BasicStroke mainStroke() {
        return new BasicStroke(STROKE_MAIN, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static BasicStroke detailStroke() {
        return new BasicStroke(STROKE_DETAIL, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static void fillAndStroke(Graphics2D g, Shape shape) {
        g.setColor(PAPER);
        g.fill(shape);
        g.setColor(INK);
        g.draw(shape);
    }

    private static void fillAndStroke(Graphics2D g, Shape shape, float strokeWidth) {
        Stroke prev = g.getStroke();
        g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        fillAndStroke(g, shape);
        g.setStroke(prev);
    }

    private static void fillBlack(Graphics2D g, Shape shape) {
        g.setColor(INK);
        g.fill(shape);
    }

    private static Shape circle(double cx, double cy, double r) {
        return new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
    }

    private static Shape oval(double cx, double cy, double rx, double ry) {
        return new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2);
    }

    private static Shape roundRect(double x, double y, double w, double h, double arc) {
        return new RoundRectangle2D.Double(x, y, w, h, arc, arc);
    }

    private static Shape rotatedShape(Shape s, double cx, double cy, double deg) {
        return AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(s);
    }

    private static Shape starShape(double cx, double cy, double outerR, double innerR, int points) {
        Path2D p = new Path2D.Double();
        double angle = -Math.PI / 2.0;
        double step = Math.PI / points;
        for (int i = 0; i < points * 2; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double x = cx + Math.cos(angle) * r;
            double y = cy + Math.sin(angle) * r;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
            angle += step;
        }
        p.closePath();
        return p;
    }

    private static void drawStar(Graphics2D g, double cx, double cy, double outerR, double innerR) {
        fillAndStroke(g, starShape(cx, cy, outerR, innerR, 5), STROKE_DETAIL);
    }

    private static void drawSparkle(Graphics2D g, double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy - r);
        p.quadTo(cx, cy, cx + r, cy);
        p.quadTo(cx, cy, cx, cy + r);
        p.quadTo(cx, cy, cx - r, cy);
        p.quadTo(cx, cy, cx, cy - r);
        p.closePath();
        fillAndStroke(g, p, STROKE_DETAIL);
    }

    private static void drawCuteEye(Graphics2D g, double cx, double cy, double r) {
        // Big white eye ring with dark pupil and bright sparkle (minimal solid black area)
        fillAndStroke(g, circle(cx, cy, r), STROKE_DETAIL);
        fillBlack(g, circle(cx + r * 0.08, cy + r * 0.06, r * 0.56));
        g.setColor(PAPER);
        g.fill(circle(cx - r * 0.16, cy - r * 0.22, r * 0.24));
        g.fill(circle(cx + r * 0.24, cy + r * 0.24, r * 0.10));
        g.setColor(INK);
    }

    private static void drawSimpleCuteEye(Graphics2D g, double cx, double cy, double r) {
        fillBlack(g, circle(cx, cy, r));
        g.setColor(PAPER);
        g.fill(circle(cx - r * 0.28, cy - r * 0.28, r * 0.30));
        g.setColor(INK);
    }

    private static void drawSmile(Graphics2D g, double cx, double cy, double w, double h) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - w / 2, cy);
        p.quadTo(cx, cy + h, cx + w / 2, cy);
        Stroke prev = g.getStroke();
        g.setStroke(detailStroke());
        g.draw(p);
        g.setStroke(prev);
    }

    private static void drawHappyOpenMouth(Graphics2D g, double cx, double cy, double w, double h) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - w / 2, cy);
        p.quadTo(cx, cy + h, cx + w / 2, cy);
        p.closePath();
        fillAndStroke(g, p, STROKE_DETAIL);
    }

    private static void drawCheeks(Graphics2D g, double cx, double cy, double spread, double rx, double ry) {
        fillAndStroke(g, oval(cx - spread, cy, rx, ry), 10f);
        fillAndStroke(g, oval(cx + spread, cy, rx, ry), 10f);
    }

    private static void drawMoonGround(Graphics2D g, double baseY) {
        Path2D ground = new Path2D.Double();
        ground.moveTo(150, 1870);
        ground.lineTo(150, baseY + 80);
        ground.curveTo(580, baseY - 110, 1460, baseY - 110, 1898, baseY + 80);
        ground.lineTo(1898, 1870);
        ground.closePath();
        fillAndStroke(g, ground);
    }

    private static void drawCrater(Graphics2D g, double cx, double cy, double rx, double ry) {
        fillAndStroke(g, oval(cx, cy, rx, ry), STROKE_DETAIL);
        // Inner crescent rim line
        Arc2D inner = new Arc2D.Double(cx - rx * 0.72, cy - ry * 0.65, rx * 1.44, ry * 1.25, 200, 140, Arc2D.OPEN);
        Stroke prev = g.getStroke();
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(inner);
        g.setStroke(prev);
    }

    private static void drawPuffyCloud(Graphics2D g, double cx, double cy, double scale) {
        Area cloud = new Area();
        cloud.add(new Area(circle(cx - 120 * scale, cy + 20 * scale, 95 * scale)));
        cloud.add(new Area(circle(cx - 40 * scale, cy - 45 * scale, 115 * scale)));
        cloud.add(new Area(circle(cx + 70 * scale, cy - 35 * scale, 110 * scale)));
        cloud.add(new Area(circle(cx + 150 * scale, cy + 25 * scale, 88 * scale)));
        cloud.add(new Area(roundRect(cx - 170 * scale, cy + 5 * scale, 355 * scale, 115 * scale, 60 * scale)));
        fillAndStroke(g, cloud);
    }

    private static void drawMiniPlanet(Graphics2D g, double cx, double cy, double r, boolean withRing) {
        if (withRing) {
            Shape outerBack = rotatedShape(oval(cx, cy, r * 1.85, r * 0.48), cx, cy, -20);
            Shape innerBack = rotatedShape(oval(cx, cy, r * 1.32, r * 0.28), cx, cy, -20);
            Area ringBack = new Area(outerBack);
            ringBack.subtract(new Area(innerBack));
            fillAndStroke(g, ringBack, STROKE_DETAIL);
        }
        fillAndStroke(g, circle(cx, cy, r), STROKE_DETAIL);
        if (withRing) {
            // Front ring arc overlay
            Shape clipOld = g.getClip();
            g.setClip(new Rectangle2D.Double(cx - r * 2.2, cy + 2, r * 4.4, r * 1.5));
            Shape outerFront = rotatedShape(oval(cx, cy, r * 1.85, r * 0.48), cx, cy, -20);
            Shape innerFront = rotatedShape(oval(cx, cy, r * 1.32, r * 0.28), cx, cy, -20);
            Area ringFront = new Area(outerFront);
            ringFront.subtract(new Area(innerFront));
            fillAndStroke(g, ringFront, STROKE_DETAIL);
            g.setClip(clipOld);
        }
    }

    private static void drawCuteRocketBody(Graphics2D g, double cx, double cy, double scale, double deg) {
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(deg), cx, cy);
        g.translate(cx, cy);
        g.scale(scale, scale);

        // Exhaust flames
        Path2D outerFlame = new Path2D.Double();
        outerFlame.moveTo(-125, 340);
        outerFlame.curveTo(-185, 500, -70, 620, 0, 700);
        outerFlame.curveTo(70, 620, 185, 500, 125, 340);
        outerFlame.closePath();
        fillAndStroke(g, outerFlame);

        Path2D innerFlame = new Path2D.Double();
        innerFlame.moveTo(-72, 345);
        innerFlame.curveTo(-95, 445, -35, 520, 0, 580);
        innerFlame.curveTo(35, 520, 95, 445, 72, 345);
        innerFlame.closePath();
        fillAndStroke(g, innerFlame, STROKE_DETAIL);

        // Left & right side fins
        for (int dir : new int[]{-1, 1}) {
            Path2D fin = new Path2D.Double();
            fin.moveTo(dir * 165, 110);
            fin.curveTo(dir * 320, 165, dir * 340, 325, dir * 280, 415);
            fin.curveTo(dir * 225, 355, dir * 185, 320, dir * 140, 310);
            fin.closePath();
            fillAndStroke(g, fin);
        }

        // Nozzle
        Path2D nozzle = new Path2D.Double();
        nozzle.moveTo(-135, 300);
        nozzle.lineTo(135, 300);
        nozzle.lineTo(160, 375);
        nozzle.lineTo(-160, 375);
        nozzle.closePath();
        fillAndStroke(g, nozzle);

        // Main chubby rocket body
        Path2D body = new Path2D.Double();
        body.moveTo(0, -490);
        body.curveTo(190, -340, 235, -30, 185, 305);
        body.lineTo(-185, 305);
        body.curveTo(-235, -30, -190, -340, 0, -490);
        body.closePath();
        fillAndStroke(g, body);

        // Nose cone stripe (clip to body)
        Shape oldClip = g.getClip();
        g.setClip(body);
        g.draw(new QuadCurve2D.Double(-220, -230, 0, -170, 220, -230));
        g.draw(new QuadCurve2D.Double(-220, 210, 0, 250, 220, 210));
        g.setClip(oldClip);
        // Re-stroke body outline cleanly
        g.draw(body);

        // Big round window with cute face inside
        fillAndStroke(g, circle(0, -40, 118));
        fillAndStroke(g, circle(0, -40, 86), STROKE_DETAIL);
        drawCuteEye(g, -30, -52, 21);
        drawCuteEye(g, 30, -52, 21);
        drawSmile(g, 0, -22, 42, 28);

        // Lower mini porthole
        fillAndStroke(g, circle(0, 130, 42), STROKE_DETAIL);
        fillAndStroke(g, circle(0, 130, 24), 12f);

        // Center fin in front
        Path2D centerFin = new Path2D.Double();
        centerFin.moveTo(0, 165);
        centerFin.curveTo(38, 225, 42, 330, 0, 415);
        centerFin.curveTo(-42, 330, -38, 225, 0, 165);
        centerFin.closePath();
        fillAndStroke(g, centerFin);

        g.setTransform(old);
    }

    private static void drawCuteAstronaut(Graphics2D g, double cx, double cy, double scale, boolean waving) {
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.scale(scale, scale);

        // Backpack
        fillAndStroke(g, roundRect(-210, -20, 420, 310, 68));

        // Legs & boots
        for (int dir : new int[]{-1, 1}) {
            double lx = dir < 0 ? -155 : 25;
            fillAndStroke(g, roundRect(lx, 270, 130, 225, 55));
            // Knee pad
            fillAndStroke(g, roundRect(lx + 15, 345, 100, 52, 22), STROKE_DETAIL);
            // Boot
            double bx = dir < 0 ? -172 : 12;
            fillAndStroke(g, roundRect(bx, 455, 160, 88, 42));
            g.setStroke(detailStroke());
            g.draw(new Line2D.Double(bx + 12, 505, bx + 148, 505));
            g.setStroke(mainStroke());
        }

        // Arms
        if (waving) {
            // Left arm waving up clear of helmet visor
            Path2D leftArm = new Path2D.Double();
            leftArm.moveTo(-140, 25);
            leftArm.curveTo(-310, -25, -395, -165, -335, -255);
            leftArm.curveTo(-275, -290, -230, -225, -255, -160);
            leftArm.curveTo(-265, -90, -185, -45, -120, -25);
            leftArm.closePath();
            fillAndStroke(g, leftArm);
            fillAndStroke(g, circle(-332, -252, 60));
            fillAndStroke(g, circle(-280, -230, 22), STROKE_DETAIL); // thumb
        } else {
            Path2D leftArm = new Path2D.Double();
            leftArm.moveTo(-140, 20);
            leftArm.curveTo(-290, 60, -320, 205, -260, 285);
            leftArm.curveTo(-210, 320, -160, 275, -175, 225);
            leftArm.curveTo(-185, 155, -155, 100, -120, 90);
            leftArm.closePath();
            fillAndStroke(g, leftArm);
            fillAndStroke(g, circle(-235, 285, 58));
        }
        // Right arm slightly out
        Path2D rightArm = new Path2D.Double();
        rightArm.moveTo(140, 20);
        rightArm.curveTo(285, 65, 315, 200, 255, 280);
        rightArm.curveTo(205, 315, 155, 270, 170, 220);
        rightArm.curveTo(185, 155, 155, 100, 120, 90);
        rightArm.closePath();
        fillAndStroke(g, rightArm);
        fillAndStroke(g, circle(230, 280, 58));

        // Torso
        fillAndStroke(g, roundRect(-165, -35, 330, 345, 95));
        // Belt
        fillAndStroke(g, roundRect(-165, 195, 330, 56, 26), STROKE_DETAIL);
        fillAndStroke(g, roundRect(-42, 188, 84, 70, 18), STROKE_DETAIL);

        // Chest control panel
        fillAndStroke(g, roundRect(-92, 32, 184, 132, 28), STROKE_DETAIL);
        fillAndStroke(g, circle(-46, 78, 20), 12f);
        fillAndStroke(g, circle(4, 78, 20), 12f);
        fillAndStroke(g, circle(52, 78, 20), 12f);
        fillAndStroke(g, roundRect(-60, 118, 120, 24, 12), 12f);

        // Neck ring
        fillAndStroke(g, roundRect(-125, -72, 250, 54, 26));

        // Helmet
        fillAndStroke(g, circle(0, -255, 225));
        // Side ear pods
        fillAndStroke(g, roundRect(-252, -295, 42, 92, 20));
        fillAndStroke(g, roundRect(210, -295, 42, 92, 20));
        // Antenna on helmet
        g.draw(new Line2D.Double(232, -295, 248, -420));
        fillAndStroke(g, circle(250, -432, 24));

        // Large rounded visor
        fillAndStroke(g, roundRect(-168, -385, 336, 255, 110));

        // Cute face inside visor
        drawCuteEye(g, -64, -270, 34);
        drawCuteEye(g, 64, -270, 34);
        drawCheeks(g, 0, -220, 108, 28, 16);
        drawHappyOpenMouth(g, 0, -218, 66, 40);

        // Visor shine
        Arc2D shine = new Arc2D.Double(-140, -365, 90, 65, 110, 75, Arc2D.OPEN);
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shine);
        g.setStroke(mainStroke());

        g.setTransform(old);
    }

    private static void drawCuteAlienBody(Graphics2D g, double cx, double cy, double scale, int eyes) {
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.scale(scale, scale);

        // Antennae
        if (eyes == 3) {
            for (double dx : new double[]{-85, 0, 85}) {
                Path2D a = new Path2D.Double();
                a.moveTo(dx * 0.65, -240);
                a.quadTo(dx * 1.1, -355, dx * 1.25, -420);
                g.draw(a);
                fillAndStroke(g, circle(dx * 1.25, -438, 36));
            }
        } else {
            for (int dir : new int[]{-1, 1}) {
                Path2D a = new Path2D.Double();
                a.moveTo(dir * 75, -245);
                a.quadTo(dir * 135, -365, dir * 185, -415);
                g.draw(a);
                fillAndStroke(g, circle(dir * 195, -428, 40));
            }
        }

        // Legs
        for (int dir : new int[]{-1, 1}) {
            fillAndStroke(g, roundRect(dir < 0 ? -125 : 25, 290, 100, 185, 48));
            fillAndStroke(g, oval(dir < 0 ? -92 : 92, 470, 78, 42));
        }

        // Arms
        for (int dir : new int[]{-1, 1}) {
            Path2D arm = new Path2D.Double();
            arm.moveTo(dir * 125, 110);
            arm.curveTo(dir * 265, 50, dir * 320, -45, dir * 280, -110);
            arm.curveTo(dir * 245, -135, dir * 210, -100, dir * 225, -55);
            arm.curveTo(dir * 235, 15, dir * 185, 55, dir * 125, 175);
            arm.closePath();
            fillAndStroke(g, arm);
            fillAndStroke(g, circle(dir * 268, -115, 46));
        }

        // Cute rounded pear body
        Path2D torso = new Path2D.Double();
        torso.moveTo(-110, 40);
        torso.curveTo(-200, 140, -195, 325, 0, 325);
        torso.curveTo(195, 325, 200, 140, 110, 40);
        torso.closePath();
        fillAndStroke(g, torso);

        // Belly spot
        fillAndStroke(g, oval(0, 195, 88, 72), STROKE_DETAIL);

        // Big friendly head
        fillAndStroke(g, oval(0, -115, 245, 205));

        // Spots on sides of head
        fillAndStroke(g, circle(-168, -185, 34), STROKE_DETAIL);
        fillAndStroke(g, circle(168, -185, 34), STROKE_DETAIL);
        fillAndStroke(g, circle(142, -238, 18), 12f);

        // Eyes
        if (eyes == 3) {
            drawCuteEye(g, -92, -118, 42);
            drawCuteEye(g, 0, -155, 48);
            drawCuteEye(g, 92, -118, 42);
        } else if (eyes == 1) {
            drawCuteEye(g, 0, -140, 74);
        } else {
            drawCuteEye(g, -82, -135, 52);
            drawCuteEye(g, 82, -135, 52);
        }

        // Cheeks & big joyful smile
        drawCheeks(g, 0, -70, 136, 30, 18);
        drawHappyOpenMouth(g, 0, -68, 92, 54);

        g.setTransform(old);
    }

    // ==================== 20 Space Adventure Pages ====================

    // 1. Cute Space Rocket
    private static void drawSpaceRocket(Graphics2D g) {
        drawStar(g, 370, 440, 92, 42);
        drawStar(g, 1660, 520, 82, 37);
        drawStar(g, 1640, 1320, 70, 32);
        drawStar(g, 390, 1360, 62, 28);
        drawSparkle(g, 610, 290, 44);
        drawSparkle(g, 1460, 880, 48);
        drawMiniPlanet(g, 420, 900, 115, true);
        drawPuffyCloud(g, 520, 1680, 1.0);
        drawPuffyCloud(g, 1520, 1680, 0.95);
        drawCuteRocketBody(g, 1024, 960, 1.32, 0);
    }

    // 2. Friendly Astronaut
    private static void drawAstronaut(Graphics2D g) {
        drawStar(g, 380, 380, 88, 40);
        drawStar(g, 1660, 400, 96, 44);
        drawStar(g, 1690, 1180, 70, 32);
        drawSparkle(g, 560, 680, 48);
        drawSparkle(g, 1520, 760, 44);
        drawMiniPlanet(g, 390, 1020, 98, true);
        drawCuteAstronaut(g, 1024, 1085, 1.48, true);
    }

    // 3. Cute Alien Character
    private static void drawCuteAlien(Graphics2D g) {
        drawStar(g, 360, 390, 82, 38);
        drawStar(g, 1680, 420, 90, 42);
        drawSparkle(g, 540, 790, 46);
        drawSparkle(g, 1540, 860, 46);
        drawMoonGround(g, 1630);
        drawCrater(g, 460, 1740, 110, 36);
        drawCrater(g, 1560, 1760, 125, 40);
        drawCrater(g, 1060, 1800, 80, 26);
        drawCuteAlienBody(g, 1024, 1065, 1.42, 3);
    }

    // 4. Saturn with Rings
    private static void drawSaturn(Graphics2D g) {
        drawStar(g, 360, 430, 88, 40);
        drawStar(g, 1660, 380, 94, 44);
        drawStar(g, 1660, 1540, 84, 38);
        drawStar(g, 400, 1500, 76, 35);
        drawSparkle(g, 1100, 310, 50);
        drawSparkle(g, 890, 1710, 48);

        double cx = 1024, cy = 1024, r = 460;

        // Back half of Saturn rings
        Shape outer1 = rotatedShape(oval(cx, cy, 850, 240), cx, cy, -18);
        Shape inner1 = rotatedShape(oval(cx, cy, 675, 182), cx, cy, -18);
        Shape outer2 = rotatedShape(oval(cx, cy, 660, 176), cx, cy, -18);
        Shape inner2 = rotatedShape(oval(cx, cy, 510, 126), cx, cy, -18);
        Area ringOuter = new Area(outer1);
        ringOuter.subtract(new Area(inner1));
        Area ringInner = new Area(outer2);
        ringInner.subtract(new Area(inner2));

        fillAndStroke(g, ringOuter);
        fillAndStroke(g, ringInner);

        // Saturn planet body
        Shape planet = circle(cx, cy, r);
        fillAndStroke(g, planet);

        // Cute wavy planet stripes clipped inside sphere
        Shape oldClip = g.getClip();
        g.setClip(planet);
        g.draw(new QuadCurve2D.Double(cx - r - 30, cy - 220, cx, cy - 165, cx + r + 30, cy - 220));
        g.draw(new QuadCurve2D.Double(cx - r - 30, cy + 165, cx, cy + 230, cx + r + 30, cy + 165));
        g.draw(new QuadCurve2D.Double(cx - r - 30, cy + 285, cx, cy + 345, cx + r + 30, cy + 285));
        g.setClip(oldClip);
        g.draw(planet);

        // Front half of rings crossing over bottom of Saturn
        AffineTransform rot = AffineTransform.getRotateInstance(Math.toRadians(-18), cx, cy);
        Shape clipMask = rot.createTransformedShape(new Rectangle2D.Double(cx - 950, cy, 1900, 350));
        Area frontOuter = new Area(ringOuter);
        frontOuter.intersect(new Area(clipMask));
        Area frontInner = new Area(ringInner);
        frontInner.intersect(new Area(clipMask));
        fillAndStroke(g, frontOuter);
        fillAndStroke(g, frontInner);

        // Sweet smiling face on Saturn
        drawCuteEye(g, cx - 125, cy - 45, 50);
        drawCuteEye(g, cx + 125, cy - 45, 50);
        drawCheeks(g, cx, cy + 32, 185, 42, 24);
        drawHappyOpenMouth(g, cx, cy + 35, 118, 70);
    }

    // 5. Earth and Moon
    private static void drawEarthAndMoon(Graphics2D g) {
        drawStar(g, 360, 420, 82, 38);
        drawStar(g, 1690, 1460, 78, 36);
        drawStar(g, 1140, 320, 68, 32);
        drawSparkle(g, 420, 1520, 50);
        drawSparkle(g, 1740, 960, 44);

        // Curved dashed orbit arc around Earth
        Stroke prev = g.getStroke();
        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{42f, 38f}, 0f));
        g.draw(new Arc2D.Double(280, 340, 1480, 1380, 210, 195, Arc2D.OPEN));
        g.setStroke(prev);

        // Big smiling Earth
        double ex = 820, ey = 1090, er = 520;
        Shape earth = circle(ex, ey, er);
        fillAndStroke(g, earth);

        Shape oldClip = g.getClip();
        g.setClip(earth);
        // Chunky kid-friendly continents around the face
        Path2D c1 = new Path2D.Double();
        c1.moveTo(ex - 420, ey - 310);
        c1.curveTo(ex - 160, ey - 480, ex + 40, ey - 320, ex - 40, ey - 180);
        c1.curveTo(ex - 180, ey - 120, ex - 250, ey - 40, ex - 440, ey - 10);
        c1.closePath();
        fillAndStroke(g, c1);

        Path2D c2 = new Path2D.Double();
        c2.moveTo(ex + 210, ey - 280);
        c2.curveTo(ex + 380, ey - 250, ex + 500, ey - 90, ex + 420, ey + 90);
        c2.curveTo(ex + 320, ey + 110, ex + 260, ey - 40, ex + 190, ey - 120);
        c2.closePath();
        fillAndStroke(g, c2);

        Path2D c3 = new Path2D.Double();
        c3.moveTo(ex - 260, ey + 260);
        c3.curveTo(ex - 110, ey + 220, ex + 10, ey + 340, ex - 50, ey + 490);
        c3.curveTo(ex - 210, ey + 520, ex - 380, ey + 400, ex - 260, ey + 260);
        c3.closePath();
        fillAndStroke(g, c3);

        Path2D c4 = new Path2D.Double();
        c4.moveTo(ex + 170, ey + 240);
        c4.curveTo(ex + 330, ey + 210, ex + 430, ey + 320, ex + 340, ey + 450);
        c4.curveTo(ex + 200, ey + 460, ex + 110, ey + 330, ex + 170, ey + 240);
        c4.closePath();
        fillAndStroke(g, c4);
        g.setClip(oldClip);
        g.draw(earth);

        // Happy face on Earth
        drawCuteEye(g, ex - 108, ey - 25, 48);
        drawCuteEye(g, ex + 108, ey - 25, 48);
        drawCheeks(g, ex, ey + 55, 165, 38, 22);
        drawHappyOpenMouth(g, ex, ey + 55, 108, 66);

        // Friendly Moon buddy
        double mx = 1525, my = 620, mr = 250;
        fillAndStroke(g, circle(mx, my, mr));
        drawCrater(g, mx - 135, my - 110, 44, 34);
        drawCrater(g, mx + 135, my - 80, 38, 28);
        drawCrater(g, mx + 100, my + 125, 50, 34);
        drawCrater(g, mx - 120, my + 105, 32, 24);
        drawCuteEye(g, mx - 58, my - 15, 28);
        drawCuteEye(g, mx + 58, my - 15, 28);
        drawSmile(g, mx, my + 34, 70, 40);
    }

    // 6. Space Station
    private static void drawSpaceStation(Graphics2D g) {
        drawStar(g, 380, 380, 88, 40);
        drawStar(g, 1660, 410, 82, 38);
        drawStar(g, 420, 1620, 76, 34);
        drawStar(g, 1620, 1620, 90, 42);
        drawMiniPlanet(g, 1140, 1650, 102, true);
        drawSparkle(g, 1024, 310, 48);

        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(-16), 1024, 1024);

        // Central horizontal truss bar
        fillAndStroke(g, roundRect(260, 990, 1528, 68, 28));

        // 4 Large Solar Panels (2 left, 2 right)
        double[] panelXs = {280, 505, 1325, 1550};
        for (double px : panelXs) {
            // Top wing
            fillAndStroke(g, roundRect(px, 500, 190, 445, 22));
            // Bottom wing
            fillAndStroke(g, roundRect(px, 1103, 190, 445, 22));
            // Connectors
            fillAndStroke(g, roundRect(px + 78, 945, 34, 48, 8), STROKE_DETAIL);
            fillAndStroke(g, roundRect(px + 78, 1055, 34, 48, 8), STROKE_DETAIL);

            // Clean large grid lines inside solar wings
            g.setStroke(detailStroke());
            g.draw(new Line2D.Double(px + 95, 500, px + 95, 945));
            g.draw(new Line2D.Double(px, 648, px + 190, 648));
            g.draw(new Line2D.Double(px, 796, px + 190, 796));
            g.draw(new Line2D.Double(px + 95, 1103, px + 95, 1548));
            g.draw(new Line2D.Double(px, 1251, px + 190, 1251));
            g.draw(new Line2D.Double(px, 1399, px + 190, 1399));
            g.setStroke(mainStroke());
        }

        // Main vertical habitat module
        fillAndStroke(g, roundRect(885, 650, 278, 740, 120));
        // Horizontal docking arms
        fillAndStroke(g, roundRect(725, 932, 598, 184, 70));
        // Top cupola dome
        fillAndStroke(g, roundRect(932, 515, 184, 155, 80));
        fillAndStroke(g, circle(1024, 595, 44), STROKE_DETAIL);
        // Bottom dish
        g.draw(new Line2D.Double(1024, 1390, 1024, 1465));
        Path2D dish = new Path2D.Double();
        dish.moveTo(914, 1480);
        dish.quadTo(1024, 1590, 1134, 1480);
        dish.closePath();
        fillAndStroke(g, dish);

        // Big friendly round observation windows
        fillAndStroke(g, circle(1024, 1024, 108));
        fillAndStroke(g, circle(1024, 1024, 74), STROKE_DETAIL);
        drawCuteEye(g, 998, 1012, 18);
        drawCuteEye(g, 1050, 1012, 18);
        drawSmile(g, 1024, 1038, 38, 22);

        fillAndStroke(g, circle(810, 1024, 42), STROKE_DETAIL);
        fillAndStroke(g, circle(1238, 1024, 42), STROKE_DETAIL);
        fillAndStroke(g, roundRect(945, 765, 158, 76, 36), STROKE_DETAIL);
        fillAndStroke(g, roundRect(945, 1210, 158, 76, 36), STROKE_DETAIL);

        g.setTransform(old);
    }

    // 7. Space Exploration Rover
    private static void drawSpaceRover(Graphics2D g) {
        drawStar(g, 370, 390, 84, 38);
        drawStar(g, 1650, 380, 92, 42);
        drawMiniPlanet(g, 1610, 680, 112, true);
        drawSparkle(g, 760, 360, 44);
        drawMoonGround(g, 1490);
        drawCrater(g, 410, 1710, 100, 34);
        drawCrater(g, 1620, 1730, 115, 38);
        drawCrater(g, 1060, 1785, 86, 28);

        // Antenna dish at back
        g.draw(new Line2D.Double(620, 920, 560, 690));
        Path2D dish = new Path2D.Double();
        dish.moveTo(455, 625);
        dish.quadTo(535, 775, 665, 660);
        dish.closePath();
        fillAndStroke(g, dish);
        fillAndStroke(g, circle(532, 600, 26), STROKE_DETAIL);

        // Tall camera mast on front
        fillAndStroke(g, roundRect(1235, 560, 62, 380, 26));
        fillAndStroke(g, roundRect(1140, 455, 290, 155, 58));
        // Cute camera eyes
        drawCuteEye(g, 1225, 532, 46);
        drawCuteEye(g, 1345, 532, 46);
        // Cute antenna on head
        g.draw(new Line2D.Double(1285, 455, 1285, 365));
        fillAndStroke(g, circle(1285, 348, 28));

        // Suspension struts
        g.setStroke(new BasicStroke(28f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(650, 1180, 520, 1410));
        g.draw(new Line2D.Double(1024, 1180, 1024, 1410));
        g.draw(new Line2D.Double(1390, 1180, 1520, 1410));
        g.setStroke(mainStroke());

        // Main rover body
        fillAndStroke(g, roundRect(510, 910, 1020, 315, 76));
        // Side bumper
        fillAndStroke(g, roundRect(445, 1030, 88, 120, 30));
        fillAndStroke(g, roundRect(1505, 1030, 88, 120, 30));

        // Decorative panels on body
        fillAndStroke(g, roundRect(590, 975, 280, 170, 32), STROKE_DETAIL);
        fillAndStroke(g, roundRect(920, 975, 240, 170, 32), STROKE_DETAIL);
        fillAndStroke(g, roundRect(1210, 975, 240, 170, 32), STROKE_DETAIL);
        // Knobs & smile inside center panel
        fillAndStroke(g, circle(985, 1035, 22), 12f);
        fillAndStroke(g, circle(1095, 1035, 22), 12f);
        drawSmile(g, 1040, 1075, 86, 36);

        // Solar wing tail
        fillAndStroke(g, roundRect(360, 875, 240, 72, 24), STROKE_DETAIL);

        // 3 Big chunky wheels
        for (double wx : new double[]{520, 1024, 1520}) {
            fillAndStroke(g, circle(wx, 1425, 165));
            fillAndStroke(g, circle(wx, 1425, 92), STROKE_DETAIL);
            fillAndStroke(g, circle(wx, 1425, 38), STROKE_DETAIL);
            // Wheel tread notches
            for (int a = 0; a < 8; a++) {
                double rad = Math.toRadians(a * 45);
                g.draw(new Line2D.Double(
                    wx + Math.cos(rad) * 122, 1425 + Math.sin(rad) * 122,
                    wx + Math.cos(rad) * 158, 1425 + Math.sin(rad) * 158
                ));
            }
        }
    }

    // 8. Satellite in Orbit
    private static void drawSatellite(Graphics2D g) {
        drawStar(g, 380, 400, 86, 40);
        drawStar(g, 1650, 430, 80, 36);
        drawStar(g, 1630, 1540, 88, 40);
        drawSparkle(g, 600, 1470, 50);

        // Earth curve peeking at bottom
        Path2D earth = new Path2D.Double();
        earth.moveTo(150, 1870);
        earth.lineTo(150, 1680);
        earth.curveTo(620, 1480, 1428, 1480, 1898, 1680);
        earth.lineTo(1898, 1870);
        earth.closePath();
        fillAndStroke(g, earth);
        // Signal waves from dish
        g.setStroke(detailStroke());
        for (double r : new double[]{90, 165, 240}) {
            g.draw(new Arc2D.Double(860 - r, 1280 - r, r * 2, r * 2, 225, 70, Arc2D.OPEN));
        }
        g.setStroke(mainStroke());

        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(22), 1024, 900);

        // Wing connectors
        fillAndStroke(g, roundRect(265, 865, 1518, 70, 26));

        // Left & right big solar wings
        double[] wingXs = {245, 1275};
        for (double wx : wingXs) {
            fillAndStroke(g, roundRect(wx, 695, 525, 410, 34));
            g.setStroke(detailStroke());
            g.draw(new Line2D.Double(wx + 175, 695, wx + 175, 1105));
            g.draw(new Line2D.Double(wx + 350, 695, wx + 350, 1105));
            g.draw(new Line2D.Double(wx, 832, wx + 525, 832));
            g.draw(new Line2D.Double(wx, 968, wx + 525, 968));
            g.setStroke(mainStroke());
        }

        // Main satellite body
        fillAndStroke(g, roundRect(810, 610, 428, 580, 100));
        // Top cap & antenna
        fillAndStroke(g, roundRect(920, 505, 208, 125, 50));
        g.draw(new Line2D.Double(1024, 505, 1024, 370));
        fillAndStroke(g, circle(1024, 355, 36));

        // Friendly smiling face on body
        fillAndStroke(g, roundRect(868, 710, 312, 230, 60), STROKE_DETAIL);
        drawCuteEye(g, 962, 810, 38);
        drawCuteEye(g, 1086, 810, 38);
        drawSmile(g, 1024, 862, 84, 42);

        // Lower details
        fillAndStroke(g, circle(935, 1055, 36), STROKE_DETAIL);
        fillAndStroke(g, circle(1024, 1055, 36), STROKE_DETAIL);
        fillAndStroke(g, circle(1113, 1055, 36), STROKE_DETAIL);

        // Bottom satellite dish
        g.draw(new Line2D.Double(1024, 1190, 1024, 1255));
        Path2D dish = new Path2D.Double();
        dish.moveTo(855, 1255);
        dish.quadTo(1024, 1435, 1193, 1255);
        dish.closePath();
        fillAndStroke(g, dish);
        fillAndStroke(g, circle(1024, 1340, 26), STROKE_DETAIL);

        g.setTransform(old);
    }

    // 9. Moon Landing Scene
    private static void drawMoonLanding(Graphics2D g) {
        drawStar(g, 370, 360, 82, 38);
        drawStar(g, 1120, 310, 74, 34);
        drawStar(g, 1680, 410, 88, 40);
        drawMiniPlanet(g, 1590, 710, 125, false);
        drawCrater(g, 1525, 665, 28, 22);
        drawCrater(g, 1640, 745, 32, 22);
        drawSparkle(g, 600, 560, 46);

        // Moon surface
        drawMoonGround(g, 1410);
        drawCrater(g, 370, 1690, 115, 38);
        drawCrater(g, 990, 1740, 140, 44);
        drawCrater(g, 1645, 1705, 105, 34);

        // Flag planted on right side
        fillAndStroke(g, roundRect(1400, 960, 26, 470, 12));
        fillAndStroke(g, circle(1413, 945, 28));
        Path2D flag = new Path2D.Double();
        flag.moveTo(1426, 980);
        flag.quadTo(1560, 945, 1690, 995);
        flag.lineTo(1690, 1185);
        flag.quadTo(1560, 1135, 1426, 1170);
        flag.closePath();
        fillAndStroke(g, flag);
        drawStar(g, 1558, 1075, 58, 26);

        // Lunar lander on left
        // Legs
        g.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(520, 1165, 355, 1465));
        g.draw(new Line2D.Double(860, 1165, 1025, 1465));
        g.draw(new Line2D.Double(690, 1180, 690, 1455));
        g.setStroke(mainStroke());
        // Foot pads
        fillAndStroke(g, roundRect(290, 1450, 130, 38, 18));
        fillAndStroke(g, roundRect(960, 1450, 130, 38, 18));
        fillAndStroke(g, roundRect(625, 1440, 130, 38, 18));

        // Descent stage box
        fillAndStroke(g, roundRect(485, 1005, 410, 200, 36));
        fillAndStroke(g, roundRect(545, 1050, 110, 110, 18), STROKE_DETAIL);
        fillAndStroke(g, roundRect(725, 1050, 110, 110, 18), STROKE_DETAIL);

        // Ascent capsule
        Path2D cap = new Path2D.Double();
        cap.moveTo(510, 1005);
        cap.lineTo(445, 810);
        cap.lineTo(540, 665);
        cap.lineTo(840, 665);
        cap.lineTo(935, 810);
        cap.lineTo(870, 1005);
        cap.closePath();
        fillAndStroke(g, cap);

        // Cute round hatch window
        fillAndStroke(g, circle(690, 815, 88));
        fillAndStroke(g, circle(690, 815, 58), STROKE_DETAIL);
        drawStar(g, 690, 815, 32, 15);
        // Dish on top
        g.draw(new Line2D.Double(690, 665, 690, 590));
        fillAndStroke(g, circle(690, 575, 28));

        // Small happy astronaut next to flag
        drawCuteAstronaut(g, 1190, 1140, 0.66, true);
    }

    // 10. Alien Family
    private static void drawAlienFamily(Graphics2D g) {
        drawStar(g, 370, 370, 80, 36);
        drawStar(g, 1024, 300, 74, 34);
        drawStar(g, 1680, 390, 84, 38);
        drawMiniPlanet(g, 330, 560, 72, true);
        drawSparkle(g, 1660, 720, 44);

        drawMoonGround(g, 1560);
        drawCrater(g, 430, 1740, 96, 32);
        drawCrater(g, 1610, 1740, 108, 36);

        // Dad alien (left, 2 eyes)
        drawCuteAlienBody(g, 585, 1095, 0.96, 2);
        // Mom alien (right, 3 eyes)
        drawCuteAlienBody(g, 1460, 1110, 0.92, 3);
        // Baby alien (center front, 1 cute big eye)
        drawCuteAlienBody(g, 1024, 1280, 0.62, 1);

        // Cute floating heart outline between parents
        Path2D heart = new Path2D.Double();
        double hx = 1024, hy = 720;
        heart.moveTo(hx, hy + 80);
        heart.curveTo(hx - 140, hy - 10, hx - 125, hy - 140, hx, hy - 65);
        heart.curveTo(hx + 125, hy - 140, hx + 140, hy - 10, hx, hy + 80);
        heart.closePath();
        fillAndStroke(g, heart);
    }

    // 11. Galaxy and Stars
    private static void drawGalaxy(Graphics2D g) {
        double cx = 1024, cy = 1024;

        // Swirl arms (thick closed ribbons so kids can flood-fill each arm in a different color!)
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        for (int arm = 0; arm < 3; arm++) {
            double rotDeg = arm * 120;
            Path2D ribbon = new Path2D.Double();
            ribbon.moveTo(60, -145);
            ribbon.curveTo(340, -340, 740, -160, 760, 260);
            ribbon.curveTo(605, 80, 360, -20, 130, 80);
            ribbon.closePath();
            fillAndStroke(g, rotatedShape(ribbon, 0, 0, rotDeg));
        }
        // Smiling galaxy center core
        fillAndStroke(g, circle(0, 0, 255));
        fillAndStroke(g, circle(0, 0, 195), STROKE_DETAIL);
        drawCuteEye(g, -68, -28, 38);
        drawCuteEye(g, 68, -28, 38);
        drawCheeks(g, 0, 28, 112, 26, 16);
        drawHappyOpenMouth(g, 0, 30, 76, 48);
        g.setTransform(old);

        // Big friendly surrounding stars & tiny planets
        drawStar(g, 380, 420, 108, 48);
        drawStar(g, 1660, 410, 96, 44);
        drawStar(g, 390, 1620, 98, 44);
        drawStar(g, 1650, 1610, 112, 50);
        drawMiniPlanet(g, 1024, 290, 78, true);
        drawMiniPlanet(g, 320, 1080, 78, false);
        drawSparkle(g, 1730, 1040, 58);
        drawSparkle(g, 1024, 1740, 58);
    }

    // 12. Smiling Comet
    private static void drawComet(Graphics2D g) {
        drawStar(g, 420, 410, 86, 40);
        drawStar(g, 1640, 1520, 94, 42);
        drawStar(g, 920, 340, 70, 32);
        drawStar(g, 430, 1610, 80, 36);
        drawSparkle(g, 1520, 410, 52);
        drawSparkle(g, 1120, 1650, 48);

        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(-34), 1024, 1024);

        // Outer streaming comet tail
        Path2D tail1 = new Path2D.Double();
        tail1.moveTo(680, 720);
        tail1.curveTo(1180, 610, 1580, 690, 1890, 830);
        tail1.curveTo(1620, 895, 1460, 925, 1780, 1024);
        tail1.curveTo(1480, 1120, 1640, 1175, 1875, 1235);
        tail1.curveTo(1540, 1345, 1160, 1410, 680, 1320);
        tail1.closePath();
        fillAndStroke(g, tail1);

        // Middle tail stripe
        Path2D tail2 = new Path2D.Double();
        tail2.moveTo(710, 830);
        tail2.curveTo(1120, 760, 1420, 810, 1620, 925);
        tail2.curveTo(1390, 990, 1350, 1040, 1595, 1110);
        tail2.curveTo(1360, 1215, 1090, 1265, 710, 1205);
        tail2.closePath();
        fillAndStroke(g, tail2);

        // Inner bright core stripe
        Path2D tail3 = new Path2D.Double();
        tail3.moveTo(735, 940);
        tail3.curveTo(990, 895, 1210, 940, 1365, 1024);
        tail3.curveTo(1210, 1110, 990, 1145, 735, 1105);
        tail3.closePath();
        fillAndStroke(g, tail3);

        // Big chubby comet head
        fillAndStroke(g, circle(620, 1024, 330));
        // Little craters on head
        drawCrater(g, 460, 855, 56, 36);
        drawCrater(g, 795, 845, 42, 30);
        drawCrater(g, 465, 1205, 48, 32);

        // Cute smiling face (counter-rotated slightly to stay adorable)
        g.rotate(Math.toRadians(34), 620, 1024);
        drawCuteEye(g, 515, 985, 48);
        drawCuteEye(g, 725, 985, 48);
        drawCheeks(g, 620, 1060, 152, 36, 22);
        drawHappyOpenMouth(g, 620, 1062, 108, 66);

        g.setTransform(old);
    }

    // 13. Friendly Spaceship (UFO)
    private static void drawSpaceship(Graphics2D g) {
        drawStar(g, 380, 410, 86, 40);
        drawStar(g, 1660, 420, 92, 42);
        drawStar(g, 360, 1340, 74, 34);
        drawStar(g, 1680, 1360, 76, 34);
        drawSparkle(g, 1024, 300, 48);

        // Tractor beam shining down
        Path2D beam = new Path2D.Double();
        beam.moveTo(820, 1245);
        beam.lineTo(1228, 1245);
        beam.lineTo(1520, 1810);
        beam.lineTo(528, 1810);
        beam.closePath();
        fillAndStroke(g, beam);
        // Cute wavy rings inside beam
        g.setStroke(detailStroke());
        g.draw(new QuadCurve2D.Double(755, 1390, 1024, 1445, 1293, 1390));
        g.draw(new QuadCurve2D.Double(655, 1575, 1024, 1645, 1393, 1575));
        g.setStroke(mainStroke());

        // Little cute alien floating inside the beam!
        drawStar(g, 1024, 1580, 72, 32);

        // Landing feet
        for (int dir : new int[]{-1, 1}) {
            g.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(1024 + dir * 320, 1170, 1024 + dir * 390, 1280));
            g.setStroke(mainStroke());
            fillAndStroke(g, oval(1024 + dir * 395, 1290, 56, 26));
        }

        // Bottom engine bowl
        fillAndStroke(g, oval(1024, 1210, 290, 95));

        // Glass dome (tall enough to clearly show the friendly alien pilot!)
        Path2D dome = new Path2D.Double();
        dome.moveTo(640, 960);
        dome.curveTo(640, 420, 1408, 420, 1408, 960);
        dome.closePath();
        fillAndStroke(g, dome);

        // Friendly smiling face peeking inside glass dome
        fillAndStroke(g, oval(1024, 755, 175, 130), STROKE_DETAIL);
        g.draw(new Line2D.Double(958, 634, 920, 558));
        fillAndStroke(g, circle(913, 543, 22), STROKE_DETAIL);
        g.draw(new Line2D.Double(1090, 634, 1128, 558));
        fillAndStroke(g, circle(1135, 543, 22), STROKE_DETAIL);
        drawCuteEye(g, 962, 740, 34);
        drawCuteEye(g, 1086, 740, 34);
        drawSmile(g, 1024, 785, 84, 46);

        // Main wide saucer body
        fillAndStroke(g, oval(1024, 1045, 740, 210));
        // Decorative upper rim line
        fillAndStroke(g, oval(1024, 968, 515, 82), STROKE_DETAIL);

        // Big round glowing saucer lights
        double[] lx = {450, 675, 905, 1143, 1373, 1598};
        double[] ly = {1045, 1110, 1140, 1140, 1110, 1045};
        for (int i = 0; i < lx.length; i++) {
            fillAndStroke(g, circle(lx[i], ly[i], 52));
        }
    }

    // 14. Cute Space Robot
    private static void drawSpaceRobot(Graphics2D g) {
        drawStar(g, 370, 410, 86, 40);
        drawStar(g, 1670, 420, 92, 42);
        drawSparkle(g, 420, 1280, 48);
        drawSparkle(g, 1630, 1260, 48);
        drawMoonGround(g, 1660);
        drawCrater(g, 460, 1775, 96, 30);
        drawCrater(g, 1560, 1780, 108, 34);

        // Antennae
        g.draw(new Line2D.Double(1024, 480, 1024, 330));
        fillAndStroke(g, circle(1024, 308, 42));

        // Robot legs
        for (int dir : new int[]{-1, 1}) {
            fillAndStroke(g, roundRect(dir < 0 ? 790 : 1090, 1390, 168, 225, 42));
            // Joint lines
            g.setStroke(detailStroke());
            g.draw(new Line2D.Double(dir < 0 ? 790 : 1090, 1465, dir < 0 ? 958 : 1258, 1465));
            g.draw(new Line2D.Double(dir < 0 ? 790 : 1090, 1530, dir < 0 ? 958 : 1258, 1530));
            g.setStroke(mainStroke());
            // Boots
            fillAndStroke(g, roundRect(dir < 0 ? 745 : 1075, 1595, 228, 95, 45));
        }

        // Robot arms (left waving up, right down)
        // Left arm
        fillAndStroke(g, roundRect(485, 815, 240, 92, 44));
        fillAndStroke(g, roundRect(485, 650, 92, 235, 44));
        // C-shaped claw hand
        fillAndStroke(g, circle(531, 610, 62));
        fillAndStroke(g, circle(531, 588, 26), STROKE_DETAIL);

        // Right arm
        fillAndStroke(g, roundRect(1320, 960, 235, 92, 44));
        fillAndStroke(g, roundRect(1465, 960, 92, 240, 44));
        fillAndStroke(g, circle(1511, 1235, 62));
        fillAndStroke(g, circle(1511, 1255, 26), STROKE_DETAIL);

        // Shoulder joints
        fillAndStroke(g, circle(695, 1005, 58));
        fillAndStroke(g, circle(1353, 1005, 58));

        // Torso
        fillAndStroke(g, roundRect(710, 910, 628, 505, 88));
        // Big heart screen on chest
        fillAndStroke(g, roundRect(805, 1000, 438, 260, 48), STROKE_DETAIL);
        // Cute buttons & lightning/star badge
        fillAndStroke(g, circle(895, 1335, 34), STROKE_DETAIL);
        fillAndStroke(g, circle(1024, 1335, 34), STROKE_DETAIL);
        fillAndStroke(g, circle(1153, 1335, 34), STROKE_DETAIL);
        drawStar(g, 1024, 1130, 82, 38);

        // Neck
        fillAndStroke(g, roundRect(930, 855, 188, 72, 24));

        // Side ear knobs
        fillAndStroke(g, roundRect(625, 600, 84, 145, 32));
        fillAndStroke(g, roundRect(1339, 600, 84, 145, 32));

        // Big friendly head
        fillAndStroke(g, roundRect(695, 470, 658, 405, 120));
        // Screen face
        fillAndStroke(g, roundRect(765, 540, 518, 265, 76), STROKE_DETAIL);
        drawCuteEye(g, 910, 660, 52);
        drawCuteEye(g, 1138, 660, 52);
        drawCheeks(g, 1024, 722, 168, 32, 18);
        drawHappyOpenMouth(g, 1024, 722, 100, 52);
    }

    // 15. Astronaut Walking on the Moon
    private static void drawAstronautOnMoon(Graphics2D g) {
        drawStar(g, 380, 380, 84, 38);
        drawStar(g, 1650, 390, 90, 42);
        drawStar(g, 980, 310, 66, 30);
        drawMiniPlanet(g, 420, 690, 128, true);
        drawSparkle(g, 1520, 670, 48);

        // Curving moon horizon
        drawMoonGround(g, 1470);
        drawCrater(g, 370, 1675, 115, 36);
        drawCrater(g, 1645, 1690, 120, 40);
        drawCrater(g, 1120, 1775, 84, 28);

        // Cute footprints trailing behind astronaut
        for (double[] fp : new double[][]{{430, 1565}, {585, 1530}, {740, 1560}}) {
            fillAndStroke(g, rotatedShape(oval(fp[0], fp[1], 44, 24), fp[0], fp[1], -12), STROKE_DETAIL);
        }

        // Cute smiling Earth floating in top-right sky
        fillAndStroke(g, circle(1555, 680, 130));
        drawCuteEye(g, 1515, 665, 18);
        drawCuteEye(g, 1595, 665, 18);
        drawSmile(g, 1555, 698, 48, 28);

        // Flag held / standing right behind
        drawCuteAstronaut(g, 1085, 1080, 1.18, true);

        // Little cute moon rock
        Path2D rock = new Path2D.Double();
        rock.moveTo(1485, 1495);
        rock.curveTo(1475, 1365, 1640, 1335, 1705, 1445);
        rock.lineTo(1715, 1510);
        rock.closePath();
        fillAndStroke(g, rock);
    }

    // 16. Rocket Launching into Space
    private static void drawRocketLaunch(Graphics2D g) {
        drawStar(g, 360, 380, 88, 40);
        drawStar(g, 1680, 360, 92, 42);
        drawStar(g, 1620, 740, 70, 32);
        drawSparkle(g, 520, 760, 48);
        drawMiniPlanet(g, 410, 560, 84, true);

        // Ground & launch pad billowing smoke clouds
        drawPuffyCloud(g, 490, 1635, 1.35);
        drawPuffyCloud(g, 1555, 1635, 1.35);

        // Big vertical smoke plume trail beneath rocket
        Path2D plume = new Path2D.Double();
        plume.moveTo(860, 1250);
        plume.curveTo(790, 1430, 690, 1590, 620, 1720);
        plume.lineTo(1428, 1720);
        plume.curveTo(1358, 1590, 1258, 1430, 1188, 1250);
        plume.closePath();
        fillAndStroke(g, plume);

        // Rocket blasting off straight up!
        drawCuteRocketBody(g, 1024, 830, 1.12, 0);

        // Billowing puff clouds cleanly layered in front of plume base
        drawPuffyCloud(g, 765, 1585, 0.85);
        drawPuffyCloud(g, 1285, 1585, 0.85);
        drawPuffyCloud(g, 1024, 1665, 1.25);
    }

    // 17. Fantasy Ringed Planet
    private static void drawRingedPlanet(Graphics2D g) {
        drawStar(g, 360, 380, 90, 42);
        drawStar(g, 1690, 390, 84, 38);
        drawStar(g, 400, 1640, 80, 36);
        drawStar(g, 1660, 1610, 96, 44);
        drawSparkle(g, 1024, 290, 50);

        double cx = 1024, cy = 1024, r = 415;

        // Back fantasy double ring
        Shape outerBack = rotatedShape(oval(cx, cy, 855, 210), cx, cy, 18);
        Shape innerBack = rotatedShape(oval(cx, cy, 620, 142), cx, cy, 18);
        Area ringBack = new Area(outerBack);
        ringBack.subtract(new Area(innerBack));
        fillAndStroke(g, ringBack);

        // Orbiting little star-moon charm on top right
        drawStar(g, 1560, 690, 92, 42);
        // Cute orbiting mini heart planet on left
        fillAndStroke(g, circle(425, 1295, 92));
        fillAndStroke(g, circle(392, 1265, 24), STROKE_DETAIL);

        // Planet sphere with fun big polka dots & stripes
        Shape planet = circle(cx, cy, r);
        fillAndStroke(g, planet);

        Shape oldClip = g.getClip();
        g.setClip(planet);
        g.draw(new QuadCurve2D.Double(cx - r - 20, cy - 180, cx, cy - 260, cx + r + 20, cy - 180));
        g.draw(new QuadCurve2D.Double(cx - r - 20, cy + 200, cx, cy + 120, cx + r + 20, cy + 200));
        fillAndStroke(g, circle(cx - 230, cy - 255, 62), STROKE_DETAIL);
        fillAndStroke(g, circle(cx + 225, cy - 235, 48), STROKE_DETAIL);
        fillAndStroke(g, circle(cx - 180, cy + 265, 58), STROKE_DETAIL);
        fillAndStroke(g, circle(cx + 205, cy + 275, 46), STROKE_DETAIL);
        g.setClip(oldClip);
        g.draw(planet);

        // Front ring overlay
        AffineTransform rot = AffineTransform.getRotateInstance(Math.toRadians(18), cx, cy);
        Shape frontClip = rot.createTransformedShape(new Rectangle2D.Double(cx - 950, cy, 1900, 320));
        Area frontRing = new Area(ringBack);
        frontRing.intersect(new Area(frontClip));
        fillAndStroke(g, frontRing);

        // Star charms hanging on front ring
        drawStar(g, 640, 1020, 62, 28);
        drawStar(g, 1410, 1230, 56, 26);

        // Joyful sleeping/smiling eyes face
        drawCuteEye(g, cx - 110, cy - 35, 44);
        drawCuteEye(g, cx + 110, cy - 35, 44);
        drawCheeks(g, cx, cy + 36, 162, 36, 22);
        drawHappyOpenMouth(g, cx, cy + 38, 104, 62);
    }

    // 18. Space Laboratory
    private static void drawSpaceLaboratory(Graphics2D g) {
        drawStar(g, 370, 360, 82, 38);
        drawStar(g, 1670, 380, 88, 40);
        drawMiniPlanet(g, 1610, 690, 105, true);
        drawSparkle(g, 640, 420, 44);

        // Moon floor
        drawMoonGround(g, 1545);
        drawCrater(g, 410, 1755, 96, 32);
        drawCrater(g, 1630, 1765, 105, 34);

        // Side solar panel wing left
        fillAndStroke(g, roundRect(245, 1040, 295, 210, 28));
        g.setStroke(detailStroke());
        g.draw(new Line2D.Double(343, 1040, 343, 1250));
        g.draw(new Line2D.Double(441, 1040, 441, 1250));
        g.draw(new Line2D.Double(245, 1145, 540, 1145));
        g.setStroke(mainStroke());

        // Side greenhouse dome pod right
        fillAndStroke(g, roundRect(1425, 1150, 345, 425, 145));
        fillAndStroke(g, circle(1597, 1320, 96), STROKE_DETAIL);
        // Cute little plant sprout inside lab dome
        g.draw(new Line2D.Double(1597, 1385, 1597, 1295));
        fillAndStroke(g, rotatedShape(oval(1560, 1315, 38, 22), 1560, 1315, -30), STROKE_DETAIL);
        fillAndStroke(g, rotatedShape(oval(1634, 1315, 38, 22), 1634, 1315, 30), STROKE_DETAIL);
        fillAndStroke(g, roundRect(1545, 1380, 104, 42, 16), STROKE_DETAIL);

        // Connecting tunnel
        fillAndStroke(g, roundRect(1310, 1250, 160, 160, 24));

        // Central Space Lab dome building
        // Foundation base legs
        fillAndStroke(g, roundRect(510, 1485, 920, 105, 42));
        // Main big dome
        Path2D dome = new Path2D.Double();
        dome.moveTo(525, 1495);
        dome.curveTo(525, 680, 1415, 680, 1415, 1495);
        dome.closePath();
        fillAndStroke(g, dome);

        // Telescope cleanly mounted into upper right dome roof
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(-38), 1165, 920);
        fillAndStroke(g, roundRect(1080, 860, 340, 115, 32));
        fillAndStroke(g, roundRect(1390, 840, 60, 155, 22));
        g.setTransform(old);

        // Main big dome re-drawn in front of telescope base? No, keep telescope protruding nicely:
        // Re-stroke inner base collar so mounting looks intentional
        g.draw(dome);

        // Top antenna spire
        g.draw(new Line2D.Double(970, 885, 970, 640));
        fillAndStroke(g, circle(970, 620, 36));

        // Big arched airlock door
        fillAndStroke(g, roundRect(845, 1185, 250, 310, 125));
        fillAndStroke(g, circle(970, 1300, 56), STROKE_DETAIL);
        fillAndStroke(g, circle(1035, 1390, 18), 12f);

        // Upper observation lab windows
        fillAndStroke(g, circle(725, 1170, 86));
        fillAndStroke(g, circle(725, 1170, 56), STROKE_DETAIL);
        fillAndStroke(g, circle(1215, 1170, 86));
        fillAndStroke(g, circle(1215, 1170, 56), STROKE_DETAIL);
        fillAndStroke(g, oval(970, 1020, 120, 72));
        drawStar(g, 970, 1020, 42, 19);
    }

    // 19. Astronaut Meeting Friendly Aliens
    private static void drawAlienMeeting(Graphics2D g) {
        drawStar(g, 380, 360, 82, 38);
        drawStar(g, 1024, 300, 76, 34);
        drawStar(g, 1680, 370, 86, 40);
        drawMiniPlanet(g, 1024, 570, 96, true);
        drawSparkle(g, 580, 640, 44);
        drawSparkle(g, 1460, 650, 44);

        // Little UFO parked on far upper-right background hill
        drawMoonGround(g, 1525);
        drawCrater(g, 420, 1740, 104, 34);
        drawCrater(g, 1615, 1745, 115, 36);
        drawCrater(g, 1045, 1785, 80, 26);

        // Friendly astronaut on left waving hello
        drawCuteAstronaut(g, 595, 1135, 0.94, true);
        // Cute alien 1 in center-right
        drawCuteAlienBody(g, 1215, 1175, 0.85, 2);
        // Tiny adorable alien buddy on far right
        drawCuteAlienBody(g, 1595, 1300, 0.56, 1);

        // Cheerful friendship heart floating clearly between them
        Path2D heart = new Path2D.Double();
        double hx = 975, hy = 760;
        heart.moveTo(hx, hy + 68);
        heart.curveTo(hx - 105, hy - 10, hx - 95, hy - 110, hx, hy - 50);
        heart.curveTo(hx + 95, hy - 110, hx + 105, hy - 10, hx, hy + 68);
        heart.closePath();
        fillAndStroke(g, heart);
    }

    // 20. Complete Space Adventure Scene
    private static void drawSpaceAdventureScene(Graphics2D g) {
        // Stars scattered nicely with generous margins
        drawStar(g, 330, 340, 74, 34);
        drawStar(g, 1040, 290, 68, 32);
        drawStar(g, 1715, 340, 78, 36);
        drawSparkle(g, 770, 560, 42);
        drawSparkle(g, 1460, 820, 44);

        // Big smiling ringed Saturn top-left
        drawMiniPlanet(g, 470, 630, 145, true);
        drawCuteEye(g, 430, 615, 22);
        drawCuteEye(g, 510, 615, 22);
        drawSmile(g, 470, 650, 54, 30);

        // Smiling rocket blasting diagonally across the sky (clear of alien antennae)
        drawCuteRocketBody(g, 1135, 555, 0.56, 36);

        // Cute mini UFO upper right
        fillAndStroke(g, oval(1585, 570, 115, 65), STROKE_DETAIL);
        fillAndStroke(g, oval(1585, 615, 195, 55), STROKE_DETAIL);
        fillAndStroke(g, circle(1485, 620, 18), 10f);
        fillAndStroke(g, circle(1585, 635, 18), 10f);
        fillAndStroke(g, circle(1685, 620, 18), 10f);

        // Big moon landscape at bottom
        drawMoonGround(g, 1425);
        drawCrater(g, 420, 1700, 105, 34);
        drawCrater(g, 1045, 1745, 128, 40);
        drawCrater(g, 1650, 1690, 96, 32);

        // Flag on left hill
        fillAndStroke(g, roundRect(340, 1125, 22, 340, 10));
        fillAndStroke(g, circle(351, 1110, 22), STROKE_DETAIL);
        Path2D flag = new Path2D.Double();
        flag.moveTo(362, 1140);
        flag.lineTo(540, 1140);
        flag.lineTo(500, 1215);
        flag.lineTo(540, 1290);
        flag.lineTo(362, 1290);
        flag.closePath();
        fillAndStroke(g, flag);
        drawStar(g, 435, 1215, 42, 19);

        // Happy astronaut waving in foreground left-center
        drawCuteAstronaut(g, 745, 1165, 0.80, true);
        // Cute friendly alien waving next to astronaut
        drawCuteAlienBody(g, 1265, 1215, 0.72, 2);
        // Cute tiny robot buddy on far right
        fillAndStroke(g, roundRect(1545, 1260, 165, 165, 38));
        fillAndStroke(g, roundRect(1525, 1125, 205, 125, 42));
        g.draw(new Line2D.Double(1627, 1125, 1627, 1065));
        fillAndStroke(g, circle(1627, 1050, 20), STROKE_DETAIL);
        drawCuteEye(g, 1585, 1185, 22);
        drawCuteEye(g, 1669, 1185, 22);
        drawSmile(g, 1627, 1218, 44, 22);
        drawStar(g, 1627, 1345, 42, 19);
        fillAndStroke(g, roundRect(1555, 1425, 58, 70, 20), STROKE_DETAIL);
        fillAndStroke(g, roundRect(1642, 1425, 58, 70, 20), STROKE_DETAIL);
    }

    // ==================== Flood-Fill Region Verifier ====================

    private static int verifyClosedRegions(BufferedImage img, String name) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] pixels = img.getRGB(0, 0, w, h, null, 0, w);
        boolean[] visited = new boolean[w * h];

        int bgCount = floodMark(pixels, visited, w, h, 5, 5);
        int regionCount = 0;
        for (int y = 200; y < h - 200; y += 37) {
            for (int x = 200; x < w - 200; x += 37) {
                int idx = y * w + x;
                if (!visited[idx] && isWhiteish(pixels[idx])) {
                    int area = floodMark(pixels, visited, w, h, x, y);
                    if (area > 400) {
                        regionCount++;
                    }
                }
            }
        }
        System.out.printf("Verified %-42s -> bg=%7d px, enclosed regions=%2d%n", name, bgCount, regionCount);
        return regionCount;
    }

    private static boolean isWhiteish(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return r > 200 && g > 200 && b > 200;
    }

    private static int floodMark(int[] pixels, boolean[] visited, int w, int h, int startX, int startY) {
        if (visited[startY * w + startX] || !isWhiteish(pixels[startY * w + startX])) return 0;
        int count = 0;
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        stack.push(startY * w + startX);
        while (!stack.isEmpty()) {
            int pos = stack.pop();
            if (visited[pos]) continue;
            int y = pos / w;
            int x = pos % w;
            int lx = x;
            while (lx > 0 && !visited[y * w + (lx - 1)] && isWhiteish(pixels[y * w + (lx - 1)])) lx--;
            int rx = x;
            while (rx < w - 1 && !visited[y * w + (rx + 1)] && isWhiteish(pixels[y * w + (rx + 1)])) rx++;
            boolean spanAbove = false;
            boolean spanBelow = false;
            for (int cx = lx; cx <= rx; cx++) {
                int idx = y * w + cx;
                visited[idx] = true;
                count++;
                if (y > 0) {
                    boolean upOk = !visited[(y - 1) * w + cx] && isWhiteish(pixels[(y - 1) * w + cx]);
                    if (!spanAbove && upOk) { stack.push((y - 1) * w + cx); spanAbove = true; }
                    else if (spanAbove && !upOk) spanAbove = false;
                }
                if (y < h - 1) {
                    boolean dnOk = !visited[(y + 1) * w + cx] && isWhiteish(pixels[(y + 1) * w + cx]);
                    if (!spanBelow && dnOk) { stack.push((y + 1) * w + cx); spanBelow = true; }
                    else if (spanBelow && !dnOk) spanBelow = false;
                }
            }
        }
        return count;
    }

    private record PageSpec(String id, java.util.function.Consumer<Graphics2D> drawer) {}
}
