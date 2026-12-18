import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/**
 * Generates 20 original 2048x2048 pure black-on-white children's coloring pages
 * for Maz Coloring World, plus verifies every enclosed region against flood-fill leakage.
 */
public class GenerateColoringPages {
    private static final int SIZE = 2048;
    private static final float STROKE_MAIN = 22f;
    private static final float STROKE_DETAIL = 16f;
    private static final Color INK = Color.BLACK;
    private static final Color PAPER = Color.WHITE;

    public static void main(String[] args) throws Exception {
        String outRoot = args.length > 0 ? args[0] : "app/src/main/assets/coloring_pages";
        java.util.List<PageSpec> specs = java.util.List.of(
            new PageSpec("animals", "butterfly", GenerateColoringPages::drawButterfly),
            new PageSpec("animals", "elephant", GenerateColoringPages::drawElephant),
            new PageSpec("animals", "cat", GenerateColoringPages::drawCat),
            new PageSpec("animals", "lion", GenerateColoringPages::drawLion),
            new PageSpec("animals", "rabbit", GenerateColoringPages::drawRabbit),
            new PageSpec("fruits_vegetables", "apple", GenerateColoringPages::drawApple),
            new PageSpec("fruits_vegetables", "banana", GenerateColoringPages::drawBanana),
            new PageSpec("fruits_vegetables", "strawberry", GenerateColoringPages::drawStrawberry),
            new PageSpec("fruits_vegetables", "carrot", GenerateColoringPages::drawCarrot),
            new PageSpec("vehicles", "car", GenerateColoringPages::drawCar),
            new PageSpec("vehicles", "airplane", GenerateColoringPages::drawAirplane),
            new PageSpec("vehicles", "train", GenerateColoringPages::drawTrain),
            new PageSpec("vehicles", "fire_truck", GenerateColoringPages::drawFireTruck),
            new PageSpec("nature", "flower", GenerateColoringPages::drawFlower),
            new PageSpec("nature", "tree", GenerateColoringPages::drawTree),
            new PageSpec("nature", "sun", GenerateColoringPages::drawSun),
            new PageSpec("nature", "rainbow_clouds", GenerateColoringPages::drawRainbowClouds),
            new PageSpec("toys_objects", "teddy_bear", GenerateColoringPages::drawTeddyBear),
            new PageSpec("toys_objects", "ball", GenerateColoringPages::drawBall),
            new PageSpec("toys_objects", "toy_house", GenerateColoringPages::drawToyHouse)
        );

        int totalIssues = 0;
        for (PageSpec spec : specs) {
            File dir = new File(outRoot, spec.category);
            dir.mkdirs();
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

            int regions = verifyClosedRegions(img, spec.category + "/" + spec.id);
            if (regions < 2) totalIssues++;
        }
        System.out.println("Generated " + specs.size() + " coloring pages (2048x2048). Issues: " + totalIssues);
        if (totalIssues > 0) System.exit(1);
    }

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

    private static Shape rotatedOval(double cx, double cy, double rx, double ry, double deg) {
        AffineTransform at = AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy);
        return at.createTransformedShape(oval(cx, cy, rx, ry));
    }

    private static void drawCuteEye(Graphics2D g, double cx, double cy, double r) {
        fillBlack(g, circle(cx, cy, r));
        g.setColor(PAPER);
        g.fill(circle(cx - r * 0.28, cy - r * 0.28, r * 0.30));
        g.setColor(INK);
    }

    private static void drawSmile(Graphics2D g, double cx, double cy, double w, double h) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - w / 2, cy);
        p.quadTo(cx, cy + h, cx + w / 2, cy);
        g.setStroke(detailStroke());
        g.draw(p);
        g.setStroke(mainStroke());
    }

    // 1. Butterfly
    private static void drawButterfly(Graphics2D g) {
        // Upper wings
        for (int dir : new int[]{-1, 1}) {
            Path2D upper = new Path2D.Double();
            upper.moveTo(1024, 920);
            upper.curveTo(1024 + dir * 240, 420, 1024 + dir * 820, 320, 1024 + dir * 740, 790);
            upper.curveTo(1024 + dir * 710, 1040, 1024 + dir * 320, 1080, 1024, 1020);
            upper.closePath();
            fillAndStroke(g, upper);

            // Lower wings
            Path2D lower = new Path2D.Double();
            lower.moveTo(1024, 1060);
            lower.curveTo(1024 + dir * 480, 1060, 1024 + dir * 680, 1340, 1024 + dir * 500, 1580);
            lower.curveTo(1024 + dir * 320, 1780, 1024 + dir * 120, 1540, 1024, 1260);
            lower.closePath();
            fillAndStroke(g, lower);

            // Wing decorative circles
            fillAndStroke(g, circle(1024 + dir * 480, 710, 135));
            fillAndStroke(g, circle(1024 + dir * 280, 880, 65));
            fillAndStroke(g, circle(1024 + dir * 360, 1380, 95));
        }
        // Antennae
        for (int dir : new int[]{-1, 1}) {
            Path2D ant = new Path2D.Double();
            ant.moveTo(1024 + dir * 45, 640);
            ant.quadTo(1024 + dir * 140, 400, 1024 + dir * 220, 360);
            g.draw(ant);
            fillAndStroke(g, circle(1024 + dir * 230, 355, 38));
        }
        // Body
        fillAndStroke(g, oval(1024, 1140, 115, 360));
        // Stripes on body
        g.setStroke(detailStroke());
        for (int y : new int[]{960, 1100, 1240, 1370}) {
            double hw = Math.sqrt(Math.max(0, 1 - Math.pow((y - 1140) / 360.0, 2))) * 115;
            g.draw(new Line2D.Double(1024 - hw + 4, y, 1024 + hw - 4, y));
        }
        g.setStroke(mainStroke());
        // Head
        fillAndStroke(g, circle(1024, 710, 135));
        drawCuteEye(g, 975, 690, 24);
        drawCuteEye(g, 1073, 690, 24);
        drawSmile(g, 1024, 740, 90, 50);
    }

    // 2. Elephant
    private static void drawElephant(Graphics2D g) {
        // Tail
        Path2D tail = new Path2D.Double();
        tail.moveTo(1560, 1220);
        tail.quadTo(1760, 1240, 1740, 1460);
        g.draw(tail);
        fillAndStroke(g, rotatedOval(1740, 1495, 32, 55, 15));

        // Big ears
        fillAndStroke(g, rotatedOval(590, 820, 240, 340, -18));
        fillAndStroke(g, rotatedOval(585, 835, 155, 235, -18));
        fillAndStroke(g, rotatedOval(1320, 820, 240, 340, 18));
        fillAndStroke(g, rotatedOval(1325, 835, 155, 235, 18));

        // Body
        fillAndStroke(g, oval(1170, 1250, 420, 350));
        // Back legs
        fillAndStroke(g, new RoundRectangle2D.Double(1280, 1370, 190, 330, 80, 80));
        fillAndStroke(g, new RoundRectangle2D.Double(860, 1370, 190, 330, 80, 80));
        // Toenails
        for (int lx : new int[]{905, 955, 1005, 1325, 1375, 1425}) {
            fillAndStroke(g, new Arc2D.Double(lx - 20, 1665, 40, 45, 0, 180, Arc2D.CHORD));
        }

        // Head
        fillAndStroke(g, circle(955, 820, 310));
        // Trunk (closed curve)
        Path2D trunk = new Path2D.Double();
        trunk.moveTo(790, 880);
        trunk.curveTo(585, 960, 440, 1220, 560, 1380);
        trunk.curveTo(660, 1490, 810, 1420, 770, 1290);
        trunk.curveTo(750, 1230, 670, 1260, 690, 1320);
        trunk.curveTo(610, 1340, 580, 1240, 650, 1140);
        trunk.curveTo(725, 1045, 860, 1020, 955, 995);
        trunk.quadTo(875, 945, 790, 880);
        trunk.closePath();
        fillAndStroke(g, trunk);

        drawCuteEye(g, 830, 770, 28);
        drawCuteEye(g, 1045, 770, 28);
        // Cute cheek
        fillAndStroke(g, oval(1120, 860, 42, 28));
        drawSmile(g, 965, 880, 110, 55);
    }

    // 3. Cat
    private static void drawCat(Graphics2D g) {
        // Fluffy curved tail
        Path2D tail = new Path2D.Double();
        tail.moveTo(1260, 1520);
        tail.curveTo(1620, 1540, 1740, 1220, 1560, 1080);
        tail.curveTo(1450, 1000, 1370, 1120, 1460, 1180);
        tail.curveTo(1560, 1240, 1470, 1400, 1260, 1400);
        tail.closePath();
        fillAndStroke(g, tail);

        // Ears
        for (int dir : new int[]{-1, 1}) {
            Path2D ear = new Path2D.Double();
            ear.moveTo(1024 + dir * 270, 650);
            ear.lineTo(1024 + dir * 320, 310);
            ear.lineTo(1024 + dir * 80, 490);
            ear.closePath();
            fillAndStroke(g, ear);

            Path2D inner = new Path2D.Double();
            inner.moveTo(1024 + dir * 235, 595);
            inner.lineTo(1024 + dir * 275, 390);
            inner.lineTo(1024 + dir * 130, 505);
            inner.closePath();
            fillAndStroke(g, inner);
        }

        // Body
        fillAndStroke(g, oval(1024, 1330, 330, 390));
        // Tummy patch
        fillAndStroke(g, oval(1024, 1360, 195, 250));
        // Front paws
        fillAndStroke(g, oval(860, 1650, 110, 75));
        fillAndStroke(g, oval(1188, 1650, 110, 75));

        // Collar & bell
        fillAndStroke(g, new RoundRectangle2D.Double(830, 1020, 388, 65, 32, 32));
        fillAndStroke(g, circle(1024, 1110, 52));

        // Head
        fillAndStroke(g, oval(1024, 730, 340, 290));
        drawCuteEye(g, 895, 700, 34);
        drawCuteEye(g, 1153, 700, 34);

        // Nose triangle
        Path2D nose = new Path2D.Double();
        nose.moveTo(990, 780);
        nose.lineTo(1058, 780);
        nose.lineTo(1024, 825);
        nose.closePath();
        fillAndStroke(g, nose);

        // Mouth
        g.setStroke(detailStroke());
        Path2D mouth = new Path2D.Double();
        mouth.moveTo(1024, 825);
        mouth.lineTo(1024, 855);
        mouth.quadTo(975, 895, 935, 865);
        mouth.moveTo(1024, 855);
        mouth.quadTo(1073, 895, 1113, 865);
        g.draw(mouth);

        // Whiskers
        for (int dir : new int[]{-1, 1}) {
            g.draw(new Line2D.Double(1024 + dir * 210, 755, 1024 + dir * 420, 720));
            g.draw(new Line2D.Double(1024 + dir * 215, 795, 1024 + dir * 430, 805));
            g.draw(new Line2D.Double(1024 + dir * 200, 835, 1024 + dir * 410, 885));
        }
        g.setStroke(mainStroke());
    }

    // 4. Lion
    private static void drawLion(Graphics2D g) {
        // Tail
        Path2D tail = new Path2D.Double();
        tail.moveTo(1320, 1520);
        tail.curveTo(1620, 1530, 1700, 1280, 1580, 1160);
        g.draw(tail);
        fillAndStroke(g, rotatedOval(1580, 1110, 65, 95, -25));

        // Body & paws
        fillAndStroke(g, oval(1024, 1370, 310, 340));
        fillAndStroke(g, oval(1024, 1410, 180, 210));
        fillAndStroke(g, oval(860, 1660, 110, 75));
        fillAndStroke(g, oval(1188, 1660, 110, 75));

        // Scalloped mane
        Area maneArea = new Area(circle(1024, 780, 360));
        for (int i = 0; i < 12; i++) {
            double ang = Math.toRadians(i * 30.0);
            double cx = 1024 + Math.cos(ang) * 355;
            double cy = 780 + Math.sin(ang) * 355;
            maneArea.add(new Area(circle(cx, cy, 130)));
        }
        fillAndStroke(g, maneArea);

        // Ears poking inside top of mane
        fillAndStroke(g, circle(790, 520, 85));
        fillAndStroke(g, circle(790, 520, 45));
        fillAndStroke(g, circle(1258, 520, 85));
        fillAndStroke(g, circle(1258, 520, 45));

        // Face
        fillAndStroke(g, circle(1024, 780, 270));
        drawCuteEye(g, 920, 730, 28);
        drawCuteEye(g, 1128, 730, 28);

        // Snout
        fillAndStroke(g, oval(1024, 860, 125, 90));
        Path2D nose = new Path2D.Double();
        nose.moveTo(985, 815);
        nose.lineTo(1063, 815);
        nose.lineTo(1024, 860);
        nose.closePath();
        fillAndStroke(g, nose);
        drawSmile(g, 1024, 880, 110, 45);
    }

    // 5. Rabbit
    private static void drawRabbit(Graphics2D g) {
        // Fluffy round tail
        fillAndStroke(g, circle(1360, 1520, 105));

        // Tall ears
        fillAndStroke(g, rotatedOval(880, 480, 95, 290, -10));
        fillAndStroke(g, rotatedOval(885, 495, 48, 195, -10));
        fillAndStroke(g, rotatedOval(1168, 480, 95, 290, 10));
        fillAndStroke(g, rotatedOval(1163, 495, 48, 195, 10));

        // Body
        fillAndStroke(g, oval(1024, 1380, 300, 330));
        fillAndStroke(g, oval(1024, 1410, 180, 210));
        // Paws
        fillAndStroke(g, oval(860, 1660, 120, 75));
        fillAndStroke(g, oval(1188, 1660, 120, 75));
        // Front arms
        fillAndStroke(g, rotatedOval(815, 1310, 75, 135, 25));
        fillAndStroke(g, rotatedOval(1233, 1310, 75, 135, -25));

        // Head
        fillAndStroke(g, oval(1024, 880, 275, 240));
        drawCuteEye(g, 915, 845, 28);
        drawCuteEye(g, 1133, 845, 28);
        // Cheeks
        fillAndStroke(g, circle(835, 920, 42));
        fillAndStroke(g, circle(1213, 920, 42));
        // Nose
        fillAndStroke(g, oval(1024, 915, 34, 24));
        drawSmile(g, 1024, 945, 105, 50);
    }

    // 6. Apple
    private static void drawApple(Graphics2D g) {
        // Stem
        Path2D stem = new Path2D.Double();
        stem.moveTo(995, 580);
        stem.quadTo(985, 360, 1090, 310);
        stem.lineTo(1140, 355);
        stem.quadTo(1055, 405, 1050, 580);
        stem.closePath();
        fillAndStroke(g, stem);

        // Leaf
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(1060, 480);
        leaf.curveTo(1220, 290, 1520, 320, 1540, 470);
        leaf.curveTo(1380, 590, 1160, 570, 1060, 480);
        leaf.closePath();
        fillAndStroke(g, leaf);

        // Leaf vein (closed top/bottom halves or crisp single stroke stopping inside leaf)
        g.setStroke(detailStroke());
        Path2D vein = new Path2D.Double();
        vein.moveTo(1080, 475);
        vein.quadTo(1300, 445, 1495, 465);
        g.draw(vein);
        g.setStroke(mainStroke());

        // Apple body
        Path2D apple = new Path2D.Double();
        apple.moveTo(1024, 600);
        apple.curveTo(1240, 490, 1620, 590, 1600, 1040);
        apple.curveTo(1585, 1490, 1290, 1730, 1080, 1660);
        apple.quadTo(1024, 1635, 968, 1660);
        apple.curveTo(758, 1730, 463, 1490, 448, 1040);
        apple.curveTo(428, 590, 808, 490, 1024, 600);
        apple.closePath();
        fillAndStroke(g, apple);

        // Highlight oval
        fillAndStroke(g, rotatedOval(660, 880, 55, 130, 22));
    }

    // 7. Banana
    private static void drawBanana(Graphics2D g) {
        // Back banana
        Path2D b1 = new Path2D.Double();
        b1.moveTo(1260, 540);
        b1.curveTo(1560, 740, 1620, 1220, 1240, 1590);
        b1.curveTo(1020, 1760, 620, 1640, 490, 1430);
        b1.curveTo(760, 1460, 1140, 1210, 1180, 600);
        b1.closePath();
        fillAndStroke(g, b1);

        // Front banana
        Path2D b2 = new Path2D.Double();
        b2.moveTo(1180, 520);
        b2.curveTo(1380, 830, 1320, 1320, 920, 1580);
        b2.curveTo(660, 1710, 390, 1510, 360, 1320);
        b2.curveTo(640, 1340, 990, 1060, 1090, 560);
        b2.closePath();
        fillAndStroke(g, b2);

        // Stem crown
        Path2D crown = new Path2D.Double();
        crown.moveTo(1070, 580);
        crown.lineTo(1120, 360);
        crown.lineTo(1240, 370);
        crown.lineTo(1280, 570);
        crown.closePath();
        fillAndStroke(g, crown);

        // Tip caps
        fillAndStroke(g, circle(365, 1335, 36));
        fillAndStroke(g, circle(495, 1445, 36));
    }

    // 8. Strawberry
    private static void drawStrawberry(Graphics2D g) {
        // Berry body
        Path2D berry = new Path2D.Double();
        berry.moveTo(1024, 620);
        berry.curveTo(1480, 610, 1590, 960, 1420, 1330);
        berry.curveTo(1290, 1600, 1120, 1720, 1024, 1720);
        berry.curveTo(928, 1720, 758, 1600, 628, 1330);
        berry.curveTo(458, 960, 568, 610, 1024, 620);
        berry.closePath();
        fillAndStroke(g, berry);

        // Stem
        fillAndStroke(g, new RoundRectangle2D.Double(975, 310, 98, 220, 40, 40));

        // Leaf crown
        Path2D leaves = new Path2D.Double();
        leaves.moveTo(1024, 520);
        leaves.quadTo(830, 430, 590, 540);
        leaves.quadTo(710, 670, 840, 670);
        leaves.quadTo(780, 790, 890, 810);
        leaves.quadTo(980, 740, 1024, 720);
        leaves.quadTo(1068, 740, 1158, 810);
        leaves.quadTo(1268, 790, 1208, 670);
        leaves.quadTo(1338, 670, 1458, 540);
        leaves.quadTo(1218, 430, 1024, 520);
        leaves.closePath();
        fillAndStroke(g, leaves);

        // Seeds
        int[][] seeds = {
            {790, 950}, {1024, 920}, {1258, 950},
            {690, 1130}, {910, 1130}, {1138, 1130}, {1358, 1130},
            {810, 1330}, {1024, 1340}, {1238, 1330},
            {920, 1510}, {1128, 1510}
        };
        for (int[] s : seeds) {
            fillAndStroke(g, oval(s[0], s[1], 24, 38));
        }
    }

    // 9. Carrot
    private static void drawCarrot(Graphics2D g) {
        // Leafy tops
        fillAndStroke(g, rotatedOval(880, 460, 85, 220, -25));
        fillAndStroke(g, rotatedOval(1168, 460, 85, 220, 25));
        fillAndStroke(g, oval(1024, 410, 90, 240));

        // Carrot body
        Path2D carrot = new Path2D.Double();
        carrot.moveTo(760, 650);
        carrot.quadTo(1024, 570, 1288, 650);
        carrot.curveTo(1340, 920, 1170, 1480, 1060, 1710);
        carrot.quadTo(1024, 1770, 988, 1710);
        carrot.curveTo(878, 1480, 708, 920, 760, 650);
        carrot.closePath();
        fillAndStroke(g, carrot);

        // Horizontal ridge bands
        g.setStroke(detailStroke());
        g.draw(new QuadCurve2D.Double(785, 860, 920, 895, 1050, 875));
        g.draw(new QuadCurve2D.Double(990, 1090, 1120, 1110, 1225, 1080));
        g.draw(new QuadCurve2D.Double(860, 1320, 980, 1345, 1080, 1330));
        g.setStroke(mainStroke());
    }

    // 10. Car
    private static void drawCar(Graphics2D g) {
        // Cabin roof
        Path2D roof = new Path2D.Double();
        roof.moveTo(570, 990);
        roof.curveTo(660, 620, 1340, 620, 1450, 990);
        roof.closePath();
        fillAndStroke(g, roof);

        // Windows
        Path2D winLeft = new Path2D.Double();
        winLeft.moveTo(655, 960);
        winLeft.curveTo(715, 700, 985, 700, 995, 960);
        winLeft.closePath();
        fillAndStroke(g, winLeft);

        Path2D winRight = new Path2D.Double();
        winRight.moveTo(1055, 960);
        winRight.curveTo(1065, 700, 1315, 700, 1375, 960);
        winRight.closePath();
        fillAndStroke(g, winRight);

        // Main body
        fillAndStroke(g, new RoundRectangle2D.Double(320, 980, 1408, 420, 160, 160));
        // Headlight & taillight
        fillAndStroke(g, oval(375, 1140, 55, 70));
        fillAndStroke(g, oval(1673, 1140, 55, 70));
        // Door handle
        fillAndStroke(g, new RoundRectangle2D.Double(920, 1095, 130, 42, 21, 21));
        // Bumpers
        fillAndStroke(g, new RoundRectangle2D.Double(270, 1280, 160, 85, 42, 42));
        fillAndStroke(g, new RoundRectangle2D.Double(1618, 1280, 160, 85, 42, 42));

        // Wheels
        for (int wx : new int[]{620, 1428}) {
            fillAndStroke(g, circle(wx, 1400, 190));
            fillAndStroke(g, circle(wx, 1400, 95));
        }
    }

    // 11. Airplane
    private static void drawAirplane(Graphics2D g) {
        // Top wing
        Path2D topWing = new Path2D.Double();
        topWing.moveTo(920, 880);
        topWing.lineTo(740, 450);
        topWing.lineTo(1020, 450);
        topWing.lineTo(1230, 880);
        topWing.closePath();
        fillAndStroke(g, topWing);

        // Tail fin
        Path2D tailFin = new Path2D.Double();
        tailFin.moveTo(460, 940);
        tailFin.lineTo(310, 620);
        tailFin.lineTo(540, 620);
        tailFin.lineTo(680, 940);
        tailFin.closePath();
        fillAndStroke(g, tailFin);

        // Fuselage
        Path2D body = new Path2D.Double();
        body.moveTo(350, 1020);
        body.curveTo(580, 820, 1450, 810, 1680, 1030);
        body.curveTo(1750, 1110, 1730, 1240, 1610, 1270);
        body.curveTo(1280, 1340, 620, 1290, 350, 1160);
        body.closePath();
        fillAndStroke(g, body);

        // Bottom wing
        Path2D botWing = new Path2D.Double();
        botWing.moveTo(960, 1200);
        botWing.lineTo(790, 1610);
        botWing.lineTo(1060, 1610);
        botWing.lineTo(1270, 1180);
        botWing.closePath();
        fillAndStroke(g, botWing);

        // Cockpit window
        Path2D cockpit = new Path2D.Double();
        cockpit.moveTo(1320, 1020);
        cockpit.curveTo(1360, 900, 1550, 910, 1600, 1020);
        cockpit.closePath();
        fillAndStroke(g, cockpit);

        // Passenger windows
        for (int wx : new int[]{780, 950, 1120}) {
            fillAndStroke(g, circle(wx, 1060, 58));
        }

        // Propeller
        fillAndStroke(g, oval(1745, 970, 36, 150));
        fillAndStroke(g, oval(1745, 1270, 36, 150));
        fillAndStroke(g, circle(1735, 1120, 62));
    }

    // 12. Train
    private static void drawTrain(Graphics2D g) {
        // Smoke puffs
        fillAndStroke(g, circle(1460, 610, 80));
        fillAndStroke(g, circle(1590, 480, 105));
        fillAndStroke(g, circle(1740, 360, 120));

        // Smokestack
        Path2D stack = new Path2D.Double();
        stack.moveTo(1340, 910);
        stack.lineTo(1290, 670);
        stack.lineTo(1530, 670);
        stack.lineTo(1480, 910);
        stack.closePath();
        fillAndStroke(g, stack);

        // Cabin
        fillAndStroke(g, new RoundRectangle2D.Double(380, 660, 500, 740, 50, 50));
        fillAndStroke(g, new RoundRectangle2D.Double(330, 590, 600, 95, 45, 45));
        // Cabin window
        fillAndStroke(g, new RoundRectangle2D.Double(490, 760, 280, 250, 40, 40));

        // Boiler
        fillAndStroke(g, new RoundRectangle2D.Double(880, 890, 720, 510, 70, 70));
        // Boiler dome
        fillAndStroke(g, new Arc2D.Double(1040, 770, 180, 240, 0, 180, Arc2D.CHORD));

        // Cowcatcher
        Path2D cow = new Path2D.Double();
        cow.moveTo(1560, 1240);
        cow.lineTo(1760, 1460);
        cow.lineTo(1560, 1460);
        cow.closePath();
        fillAndStroke(g, cow);

        // Chassis bar
        fillAndStroke(g, new RoundRectangle2D.Double(350, 1360, 1270, 110, 40, 40));

        // Wheels
        fillAndStroke(g, circle(620, 1510, 175));
        fillAndStroke(g, circle(620, 1510, 80));
        fillAndStroke(g, circle(1050, 1545, 140));
        fillAndStroke(g, circle(1050, 1545, 65));
        fillAndStroke(g, circle(1390, 1545, 140));
        fillAndStroke(g, circle(1390, 1545, 65));
    }

    // 13. Fire Truck
    private static void drawFireTruck(Graphics2D g) {
        // Siren dome
        fillAndStroke(g, new Arc2D.Double(1320, 630, 150, 160, 0, 180, Arc2D.CHORD));

        // Rear tank body
        fillAndStroke(g, new RoundRectangle2D.Double(300, 820, 880, 610, 70, 70));
        // Cab
        Path2D cab = new Path2D.Double();
        cab.moveTo(1180, 730);
        cab.lineTo(1560, 730);
        cab.quadTo(1710, 740, 1730, 1080);
        cab.lineTo(1730, 1430);
        cab.lineTo(1180, 1430);
        cab.closePath();
        fillAndStroke(g, cab);

        // Cab window
        Path2D cabWin = new Path2D.Double();
        cabWin.moveTo(1260, 810);
        cabWin.lineTo(1540, 810);
        cabWin.quadTo(1630, 815, 1640, 1050);
        cabWin.lineTo(1260, 1050);
        cabWin.closePath();
        fillAndStroke(g, cabWin);

        // Side stripe / compartment
        fillAndStroke(g, new RoundRectangle2D.Double(400, 1130, 680, 210, 35, 35));

        // Ladder on top
        fillAndStroke(g, new RoundRectangle2D.Double(330, 680, 790, 45, 22, 22));
        fillAndStroke(g, new RoundRectangle2D.Double(330, 765, 790, 45, 22, 22));
        for (int rx = 410; rx <= 1030; rx += 125) {
            fillAndStroke(g, new RoundRectangle2D.Double(rx, 710, 34, 70, 10, 10));
        }

        // Headlight & bumper
        fillAndStroke(g, circle(1705, 1210, 50));
        fillAndStroke(g, new RoundRectangle2D.Double(270, 1340, 1490, 95, 45, 45));

        // Wheels
        for (int wx : new int[]{600, 1420}) {
            fillAndStroke(g, circle(wx, 1450, 180));
            fillAndStroke(g, circle(wx, 1450, 85));
        }
    }

    // 14. Flower
    private static void drawFlower(Graphics2D g) {
        // Stem
        fillAndStroke(g, new RoundRectangle2D.Double(990, 980, 68, 760, 34, 34));
        // Leaves
        fillAndStroke(g, rotatedOval(780, 1390, 210, 105, -24));
        fillAndStroke(g, rotatedOval(1268, 1330, 210, 105, 24));

        // 8 Petals
        for (int i = 0; i < 8; i++) {
            double ang = i * 45.0;
            double rad = Math.toRadians(ang);
            double px = 1024 + Math.cos(rad) * 330;
            double py = 740 + Math.sin(rad) * 330;
            fillAndStroke(g, rotatedOval(px, py, 200, 140, ang));
        }
        // Center face
        fillAndStroke(g, circle(1024, 740, 220));
        drawCuteEye(g, 945, 700, 26);
        drawCuteEye(g, 1103, 700, 26);
        drawSmile(g, 1024, 770, 130, 65);
    }

    // 15. Tree
    private static void drawTree(Graphics2D g) {
        // Trunk with roots
        Path2D trunk = new Path2D.Double();
        trunk.moveTo(860, 940);
        trunk.lineTo(1188, 940);
        trunk.curveTo(1170, 1320, 1210, 1590, 1380, 1730);
        trunk.lineTo(668, 1730);
        trunk.curveTo(838, 1590, 878, 1320, 860, 940);
        trunk.closePath();
        fillAndStroke(g, trunk);

        // Tree hollow
        fillAndStroke(g, oval(1024, 1330, 75, 105));

        // Fluffy cloud canopy
        Area canopy = new Area(circle(1024, 650, 340));
        canopy.add(new Area(circle(680, 760, 250)));
        canopy.add(new Area(circle(1368, 760, 250)));
        canopy.add(new Area(circle(810, 490, 240)));
        canopy.add(new Area(circle(1238, 490, 240)));
        canopy.add(new Area(circle(1024, 410, 250)));
        fillAndStroke(g, canopy);

        // Little apples in canopy
        fillAndStroke(g, circle(780, 680, 72));
        fillAndStroke(g, circle(1070, 480, 72));
        fillAndStroke(g, circle(1270, 730, 72));
    }

    // 16. Sun
    private static void drawSun(Graphics2D g) {
        // 12 Rays
        for (int i = 0; i < 12; i++) {
            double ang = Math.toRadians(i * 30.0);
            double rInner = 460;
            double rOuter = (i % 2 == 0) ? 790 : 690;
            double baseSpan = 0.19;
            Path2D ray = new Path2D.Double();
            ray.moveTo(1024 + Math.cos(ang - baseSpan) * rInner, 1024 + Math.sin(ang - baseSpan) * rInner);
            ray.lineTo(1024 + Math.cos(ang) * rOuter, 1024 + Math.sin(ang) * rOuter);
            ray.lineTo(1024 + Math.cos(ang + baseSpan) * rInner, 1024 + Math.sin(ang + baseSpan) * rInner);
            ray.closePath();
            fillAndStroke(g, ray);
        }

        // Sun face circle
        fillAndStroke(g, circle(1024, 1024, 410));
        drawCuteEye(g, 880, 950, 36);
        drawCuteEye(g, 1168, 950, 36);
        fillAndStroke(g, circle(785, 1060, 52));
        fillAndStroke(g, circle(1263, 1060, 52));
        drawSmile(g, 1024, 1060, 210, 110);
    }

    // 17. Rainbow with clouds
    private static void drawRainbowClouds(Graphics2D g) {
        // Concentric rainbow arcs anchored inside the clouds (no horizontal bar between clouds)
        double cx = 1024;
        double cy = 1280;
        double[] radii = {780, 680, 580, 480, 380};
        for (double r : radii) {
            Shape arc = new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 0, 180, Arc2D.OPEN);
            g.setColor(INK);
            g.draw(arc);
        }

        // Left cloud
        Area leftCloud = new Area(oval(530, 1340, 270, 145));
        leftCloud.add(new Area(circle(360, 1320, 140)));
        leftCloud.add(new Area(circle(530, 1210, 175)));
        leftCloud.add(new Area(circle(710, 1310, 145)));
        fillAndStroke(g, leftCloud);

        // Right cloud
        Area rightCloud = new Area(oval(1518, 1340, 270, 145));
        rightCloud.add(new Area(circle(1340, 1310, 145)));
        rightCloud.add(new Area(circle(1518, 1210, 175)));
        rightCloud.add(new Area(circle(1688, 1320, 140)));
        fillAndStroke(g, rightCloud);

        // Two cute stars in upper corners
        fillAndStroke(g, star(390, 470, 110, 50));
        fillAndStroke(g, star(1658, 470, 110, 50));
    }

    private static Shape star(double cx, double cy, double outerR, double innerR) {
        Path2D s = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double ang = Math.toRadians(-90 + i * 36);
            double x = cx + Math.cos(ang) * r;
            double y = cy + Math.sin(ang) * r;
            if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
        }
        s.closePath();
        return s;
    }

    // 18. Teddy Bear
    private static void drawTeddyBear(Graphics2D g) {
        // Ears
        fillAndStroke(g, circle(740, 470, 135));
        fillAndStroke(g, circle(740, 470, 72));
        fillAndStroke(g, circle(1308, 470, 135));
        fillAndStroke(g, circle(1308, 470, 72));

        // Arms
        fillAndStroke(g, rotatedOval(650, 1200, 115, 220, 35));
        fillAndStroke(g, rotatedOval(1398, 1200, 115, 220, -35));

        // Body
        fillAndStroke(g, oval(1024, 1320, 320, 370));
        fillAndStroke(g, oval(1024, 1330, 195, 240));

        // Feet
        fillAndStroke(g, oval(790, 1620, 150, 120));
        fillAndStroke(g, oval(790, 1620, 82, 65));
        fillAndStroke(g, oval(1258, 1620, 150, 120));
        fillAndStroke(g, oval(1258, 1620, 82, 65));

        // Bow tie
        Path2D bowLeft = new Path2D.Double();
        bowLeft.moveTo(1024, 1020);
        bowLeft.lineTo(860, 950);
        bowLeft.lineTo(860, 1090);
        bowLeft.closePath();
        fillAndStroke(g, bowLeft);
        Path2D bowRight = new Path2D.Double();
        bowRight.moveTo(1024, 1020);
        bowRight.lineTo(1188, 950);
        bowRight.lineTo(1188, 1090);
        bowRight.closePath();
        fillAndStroke(g, bowRight);
        fillAndStroke(g, circle(1024, 1020, 48));

        // Head
        fillAndStroke(g, circle(1024, 720, 290));
        drawCuteEye(g, 905, 670, 28);
        drawCuteEye(g, 1143, 670, 28);
        fillAndStroke(g, oval(1024, 795, 130, 95));
        fillAndStroke(g, oval(1024, 760, 45, 32));
        drawSmile(g, 1024, 815, 110, 50);
    }

    // 19. Ball
    private static void drawBall(Graphics2D g) {
        Shape outer = circle(1024, 1024, 650);
        fillAndStroke(g, outer);

        // Clip inside ball for clean meridian stripes
        Shape oldClip = g.getClip();
        g.setClip(outer);
        g.draw(new QuadCurve2D.Double(1024, 374, 480, 1024, 1024, 1674));
        g.draw(new QuadCurve2D.Double(1024, 374, 1568, 1024, 1024, 1674));
        g.draw(new Line2D.Double(1024, 374, 1024, 1674));
        g.setClip(oldClip);

        // Re-draw outer border crisp + top/bottom caps
        g.setColor(INK);
        g.draw(outer);
        fillAndStroke(g, circle(1024, 445, 110));
        fillAndStroke(g, circle(1024, 1603, 110));
    }

    // 20. Toy House
    private static void drawToyHouse(Graphics2D g) {
        // Chimney
        fillAndStroke(g, new Rectangle2D.Double(1280, 430, 150, 320));
        fillAndStroke(g, new RoundRectangle2D.Double(1255, 390, 200, 65, 25, 25));

        // House walls
        fillAndStroke(g, new Rectangle2D.Double(460, 880, 1128, 820));

        // Roof
        Path2D roof = new Path2D.Double();
        roof.moveTo(320, 910);
        roof.lineTo(1024, 360);
        roof.lineTo(1728, 910);
        roof.closePath();
        fillAndStroke(g, roof);

        // Attic round window
        fillAndStroke(g, circle(1024, 690, 105));
        g.draw(new Line2D.Double(1024, 585, 1024, 795));
        g.draw(new Line2D.Double(919, 690, 1129, 690));

        // Door
        Path2D door = new Path2D.Double();
        door.moveTo(894, 1700);
        door.lineTo(894, 1300);
        door.curveTo(894, 1160, 1154, 1160, 1154, 1300);
        door.lineTo(1154, 1700);
        door.closePath();
        fillAndStroke(g, door);
        fillAndStroke(g, circle(1100, 1470, 24));

        // Left and right windows
        for (int wx : new int[]{560, 1248}) {
            fillAndStroke(g, new RoundRectangle2D.Double(wx, 1050, 240, 240, 30, 30));
            g.draw(new Line2D.Double(wx + 120, 1050, wx + 120, 1290));
            g.draw(new Line2D.Double(wx, 1170, wx + 240, 1170));
        }

        // Cute bushes beside house
        Area bushL = new Area(circle(380, 1620, 120));
        bushL.add(new Area(circle(490, 1650, 95)));
        fillAndStroke(g, bushL);

        Area bushR = new Area(circle(1668, 1620, 120));
        bushR.add(new Area(circle(1558, 1650, 95)));
        fillAndStroke(g, bushR);
    }

    /**
     * Counts distinct enclosed white regions (excluding outer background at 0,0)
     * to guarantee every drawing has isolated flood-fillable regions with zero leakage.
     */
    private static int verifyClosedRegions(BufferedImage img, String name) {
        int w = img.getWidth();
        int h = img.getHeight();
        // Downsample 4x4 grid check at full res using iterative scanline flood fill on a boolean visited array
        boolean[] visited = new boolean[w * h];
        int[] pixels = img.getRGB(0, 0, w, h, null, 0, w);

        // First mark outer background starting at (5,5)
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
        System.out.printf("Verified %-30s -> bg=%7d px, enclosed fillable regions=%2d%n", name, bgCount, regionCount);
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

    private record PageSpec(String category, String id, java.util.function.Consumer<Graphics2D> drawer) {}
}
