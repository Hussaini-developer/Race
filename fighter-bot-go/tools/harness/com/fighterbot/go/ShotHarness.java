package com.fighterbot.go;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Renders the actual game (menu, ladder, workshop, fight moments) to PNGs
 * using the JVM android.graphics shim.
 */
public class ShotHarness {

    static class FakeContext extends Context {
        final AssetManager assets;
        final SharedPreferences prefs = new MemoryPrefs();

        FakeContext(String assetDir) {
            this.assets = new DirAssets(assetDir);
        }

        public SharedPreferences getSharedPreferences(String name, int mode) {
            return prefs;
        }

        public AssetManager getAssets() {
            return assets;
        }
    }

    static class DirAssets extends AssetManager {
        final String dir;

        DirAssets(String dir) {
            this.dir = dir;
        }

        public InputStream open(String name) throws java.io.IOException {
            return new FileInputStream(new File(dir, name));
        }
    }

    static class MemoryPrefs implements SharedPreferences {
        final Map<String, String> map = new HashMap<>();

        public String getString(String key, String defValue) {
            return map.getOrDefault(key, defValue);
        }

        public Editor edit() {
            return new Editor() {
                public Editor putString(String key, String value) {
                    map.put(key, value);
                    return this;
                }

                public void apply() {
                }
            };
        }
    }

    static BufferedImage render(Game game) {
        BufferedImage img = new BufferedImage(1600, 900, BufferedImage.TYPE_INT_RGB);
        Canvas c = new Canvas(img);
        game.render(c);
        return img;
    }

    static void save(BufferedImage img, String path) throws Exception {
        new File(path).getParentFile().mkdirs();
        ImageIO.write(img, "png", new File(path));
        System.out.println("saved " + path);
    }

    public static void main(String[] args) throws Exception {
        String assets = args.length > 0 ? args[0] : "/workspace/fighterbotgo/app/src/main/assets";
        String out = args.length > 1 ? args[1] : "/workspace/fighterbotgo/screenshots";
        Game game = new Game(new FakeContext(assets));
        game.attachInput(new Input(game));

        // static screens
        game.screen = Game.SC_MENU;
        save(render(game), out + "/menu.png");

        game.screen = Game.SC_LADDER;
        save(render(game), out + "/ladder.png");

        game.screen = Game.SC_WORKSHOP;
        save(render(game), out + "/workshop.png");

        // fight sequence
        game.startFight();
        game.screen = Game.SC_FIGHT;
        Fight f = game.fight;

        int frame = 0;
        int shot = 0;

        // intro (capture early so the ROUND 1 card is still visible)
        for (int i = 0; i < 30; i++) {
            game.update(1f / 60f);
            frame++;
        }
        save(render(game), out + "/fight_intro.png");
        for (int i = 0; i < 70; i++) {
            game.update(1f / 60f);
            frame++;
        }

        // approach + jab exchange
        for (int i = 0; i < 260; i++) {
            if (f.roundState == Fight.RS_FIGHT) {
                if (i < 60) f.action(6);                 // dash in
                else if (i % 40 == 0) f.action(1);       // jab
                else if (i % 55 == 0) f.action(2);       // hook
                game.input.moveDir = i > 40 && Math.abs(game.fight.player.x - game.fight.rival.x) > 150 ? 1 : 0;
            }
            game.update(1f / 60f);
            frame++;
            if (frame % 12 == 0 && shot < 30) {
                save(render(game), String.format(out + "/seq_%03d.png", shot++));
            }
        }
        save(render(game), out + "/fight_mid.png");

        // fill meter and fire overdrive
        f.player.meter = 100;
        for (int i = 0; i < 150; i++) {
            if (i == 0) f.action(4);
            game.input.moveDir = 0;
            game.update(1f / 60f);
            frame++;
            if (i % 6 == 0 && shot < 44) {
                save(render(game), String.format(out + "/seq_%03d.png", shot++));
            }
        }
        save(render(game), out + "/fight_special.png");

        // force KO on rival; capture after the white flash settles
        f.rival.hp = 4;
        f.rival.state = Bot.ST_IDLE;
        int koGuard = 0;
        for (int i = 0; i < 220; i++) {
            if (!f.rival.isDown() && f.roundState == Fight.RS_FIGHT) {
                f.rival.x = f.player.x + 140;
                f.rival.state = Bot.ST_IDLE;
                f.rival.hp = Math.min(f.rival.hp, 4);
                f.action(3);
            }
            game.input.moveDir = 0;
            game.update(1f / 60f);
            frame++;
            if (f.roundState == Fight.RS_SLOWMO) koGuard++;
            if (f.roundState == Fight.RS_SLOWMO && f.stateTimer >= 60) break;
        }
        save(render(game), out + "/fight_ko.png");
        System.out.println("slowmo frames: " + koGuard + " state: " + f.roundState);

        // block pose screenshot
        for (int i = 0; i < 10; i++) game.update(1f / 60f);
        game.input.blockHeld = true;
        game.input.moveDir = 0;
        for (int i = 0; i < 20; i++) game.update(1f / 60f);
        save(render(game), out + "/fight_block.png");
        game.input.blockHeld = false;

        System.out.println("DONE " + shot + " sequence frames");
    }
}
