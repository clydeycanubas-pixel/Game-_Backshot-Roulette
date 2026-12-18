import java.util.*;

public class Backshot {

    static final Random RND = new Random();
    static final Scanner IN = new Scanner(System.in);
    static final int MAX_HEARTS = 5;
    static final int MAX_SAME_ITEM = 3; // max copies of one item in a merchant offer
    static final int MIN_BULLETS = 2; // bullets loaded per reload: 2 to 4
    static final int MAX_BULLETS = 4;
    static final int MAX_ITEMS = 6; // max items a player can hold
    static final int MERCHANT_MIN_TURNS = 3; // merchant appears every 3 to 4 turns
    static final int MERCHANT_MAX_TURNS = 4;

//for items
    enum Item {
        COLA("Cola", "+1 HP (max " + MAX_HEARTS + ")"),
        KNIFE("Knife", "Next hit is double dmg"),
        GLASS("Glass", "Reveals if the chamber has an active bullet"),
        HANDCUFFS("Handcuffs", "Skips the opponents turn");

        final String label, description;
        Item(String label, String description){
            this.label = label;
            this.description = description;
        }
    }

    //for player
    static class Player {
        final String name;
        int hearts = MAX_HEARTS;
        final List<Item> items = new ArrayList<>();
        boolean knifeActive = false;
        boolean cuffed = false;

        Player(String name) { this.name = name; }
        boolean isAlive() { return hearts > 0; }

        String heartsBar() {
            return "<3 ".repeat(hearts) + "x".repeat(MAX_HEARTS - hearts) + "(" + hearts + "/" + MAX_HEARTS + ")";
        }
    }

    //for gun
    static class Gun {
        final boolean [] chambers = new boolean[6];
        int position = 0;

        Gun() { reload(); }

        void reload() {
            Arrays.fill(chambers, false);
            int bullets = MIN_BULLETS + RND.nextInt(MAX_BULLETS - MIN_BULLETS + 1);
            int placed = 0;

            while(placed < bullets) {
                int slot = RND.nextInt(6);
                if (!chambers[slot]) {
                    chambers[slot] = true;
                    placed++;
                }
            }
            position = 0;
            System.out.println("\n*** The gun is reloaded: 6 chambers, " + bullets + " bullet(s) hidden inside. ***");
        }

        boolean isEmpty() { return position >= 6; }
        boolean peek() { return chambers[position]; }

        boolean fire() {
            boolean bullet = chambers[position];
            chambers[position] = false;
            position++;
            return bullet;
        }

        int chambersLeft() { return 6 - position; }
        int bulletsLeft() {
            int n = 0;
            for (boolean b : chambers) if (b) n++;
            return n;
        }
    }

    //input helper
    static int askInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = IN.nextLine().trim();
            try {
                int n = Integer.parseInt(line);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) { }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    // ---------- MAIN MENU ----------
    static void showInstructions() {
        System.out.println("\n==============================");
        System.out.println("          HOW TO PLAY");
        System.out.println("==============================");

        System.out.println("\nGOAL");
        System.out.println("  Be the last player alive. Each player starts with " + MAX_HEARTS + " hearts.");

        System.out.println("\nTHE GUN");
        System.out.println("  - The gun has 6 chambers, loaded with " + MIN_BULLETS + " to " + MAX_BULLETS + " bullets in random");
        System.out.println("    chambers. Nobody can see which ones.");
        System.out.println("  - Every trigger pull uses up one chamber. The gun reloads with a new");
        System.out.println("    random set of " + MIN_BULLETS + " to " + MAX_BULLETS + " bullets as soon as the last bullet is fired,");
        System.out.println("    or after all 6 chambers are used.");
        System.out.println("  - The status screen shows how many chambers are left and how many");
        System.out.println("    live bullets remain, so you can track them.");

        System.out.println("\nYOUR TURN (choose one)");
        System.out.println("  1) Shoot your opponent: if the chamber has a bullet, they lose");
        System.out.println("     1 heart. Your turn ends either way.");
        System.out.println("  2) Shoot yourself: if the chamber has a bullet, you lose 1 heart");
        System.out.println("     and your turn ends. If it is empty, nothing happens and you");
        System.out.println("     get another action.");
        System.out.println("  3) Use an item: this is free and does NOT end your turn. You can");
        System.out.println("     use as many items as you want.");

        System.out.println("\nTHE MERCHANT");
        System.out.println("  - Arrives every " + MERCHANT_MIN_TURNS + " to " + MERCHANT_MAX_TURNS + " turns.");
        System.out.println("  - Offers 6 random items for free (max " + MAX_SAME_ITEM + " of the same item).");
        System.out.println("  - You and your opponent take turns picking. Each takes 3.");
        System.out.println("  - Items stay in your inventory until you use them.");
        System.out.println("  - You can hold a maximum of " + MAX_ITEMS + " items. If your inventory is full,");
        System.out.println("    you skip your pick, so use your items to make space.");

        System.out.println("\nITEMS");
        System.out.println("  Cola       : restores 1 heart (cannot go above " + MAX_HEARTS + ").");
        System.out.println("  Knife      : your next hit deals double damage (2 hearts).");
        System.out.println("               The effect is lost if you shoot yourself and the");
        System.out.println("               chamber is empty.");
        System.out.println("  Glass      : reveals if the current chamber has a bullet.");
        System.out.println("  Handcuffs  : your opponent skips their next turn.");

        System.out.println("\nTIPS");
        System.out.println("  - Use the Glass before you decide to shoot yourself.");
        System.out.println("  - Combine Handcuffs with the Knife to land two hits in a row.");
        System.out.println("  - Items that would do nothing (like Cola at full hearts) are");
        System.out.println("    not used up.");

        System.out.print("\nPress Enter to go back to the menu...");
        IN.nextLine();
    }

    // ---------- MERCHANT ----------
    static void visitMerchant(Player first, Player second) {
        System.out.println("\n==============================");
        System.out.println("   THE MERCHANT HAS ARRIVED!");
        System.out.println("==============================");
        System.out.println("Items are free. Each player may take 3 of the 6 offered.");

        Item[] values = Item.values();
        int[] counts = new int[values.length];
        List<Item> offer = new ArrayList<>();
        while (offer.size() < 6) {
            int idx = RND.nextInt(values.length);
            if (counts[idx] < MAX_SAME_ITEM) { // never more than 3 of the same item
                counts[idx]++;
                offer.add(values[idx]);
            }
        }

        Player[] order = { first, second };
        int[] picks = { 0, 0 };

        for (int round = 0; round < 6; round++) {
            int who = round % 2;
            Player p = order[who];
            if (p.items.size() >= MAX_ITEMS) {
                System.out.println("\n" + p.name + ": Full inventory, please use your items to make space.");
                continue; // skip this player's pick
            }
            System.out.println("\n" + p.name + ", pick an item (" + (3 - picks[who]) + " pick(s) left):");
            for (int i = 0; i < offer.size(); i++) {
                Item it = offer.get(i);
                System.out.println("  " + (i + 1) + ") " + it.label + " - " + it.description);
            }
            int choice = askInt("> ", 1, offer.size());
            Item taken = offer.remove(choice - 1);
            p.items.add(taken);
            picks[who]++;
            System.out.println(p.name + " took " + taken.label + ".");
        }
    }

    // ---------- GAME ----------
    static void showStatus(Player cur, Player other, Gun gun) {
        System.out.println("\n----------------------------------------");
        System.out.println(cur.name + ": " + cur.heartsBar());
        System.out.println(other.name + ": " + other.heartsBar());
        System.out.println("Chambers left before reload: " + gun.chambersLeft() + "  |  Live bullets: " + gun.bulletsLeft());
        System.out.println("It's " + cur.name + "'s turn." + (cur.knifeActive ? "  [KNIFE ACTIVE]" : ""));
        System.out.println("----------------------------------------");
    }

    static void useItem(Player cur, Player other, Gun gun) {
        if (cur.items.isEmpty()) {
            System.out.println("You have no items.");
            return;
        }
        System.out.println("Your items:");
        for (int i = 0; i < cur.items.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + cur.items.get(i).label);
        }
        System.out.println("  0) Back");
        int choice = askInt("> ", 0, cur.items.size());
        if (choice == 0) return;

        Item item = cur.items.get(choice - 1);
        switch (item) {
            case COLA:
                if (cur.hearts >= MAX_HEARTS) {
                    System.out.println("You're already at max hearts! Item not used.");
                    return;
                }
                cur.hearts++;
                System.out.println("You drink the cola. +1 heart.");
                break;
            case KNIFE:
                if (cur.knifeActive) {
                    System.out.println("Knife is already active! Item not used.");
                    return;
                }
                cur.knifeActive = true;
                System.out.println("You sharpen the knife. Your next hit deals double damage.");
                break;
            case GLASS:
                if (gun.isEmpty()) gun.reload();
                System.out.println("You look through the magnifying glass... the current chamber is "
                        + (gun.peek() ? "LOADED!" : "EMPTY."));
                break;
            case HANDCUFFS:
                if (other.cuffed) {
                    System.out.println(other.name + " is already cuffed! Item not used.");
                    return;
                }
                other.cuffed = true;
                System.out.println(other.name + " is handcuffed and will skip their next turn.");
                break;
        }
        cur.items.remove(choice - 1);
    }

    // returns true if the turn is over
    static boolean shoot(Player cur, Player other, Gun gun, boolean atSelf) {
        if (gun.isEmpty()) gun.reload();

        Player target = atSelf ? cur : other;
        System.out.println("\n" + cur.name + " points the gun at " + (atSelf ? "themselves" : target.name) + "...");
        System.out.println("click...");

        boolean bullet = gun.fire();
        int damage = cur.knifeActive ? 2 : 1;

        if (bullet) {
            target.hearts = Math.max(0, target.hearts - damage);
            System.out.println("BANG! " + target.name + " takes " + damage + " damage.");
            cur.knifeActive = false;
            if (gun.bulletsLeft() == 0 && target.isAlive()) {
                System.out.println("That was the last bullet!");
                gun.reload(); // reload right away when no bullets are left
            }
            return true;
        } else {
            System.out.println("Empty chamber. Nothing happens.");
            cur.knifeActive = false; // knife effect is gone on any empty chamber
            if (atSelf) {
                System.out.println("You survived, so you get another action!");
                return false;
            }
            return true;
        }
    }

    static void playGame() {
        System.out.print("\nPlayer 1 name: ");
        String n1 = IN.nextLine().trim();
        Player p1 = new Player(n1.isEmpty() ? "Player 1" : n1);
        System.out.print("Player 2 name: ");
        String n2 = IN.nextLine().trim();
        Player p2 = new Player(n2.isEmpty() ? "Player 2" : n2);

        Gun gun = new Gun();
        Player cur = p1, other = p2;
        int merchantCountdown = MERCHANT_MIN_TURNS + RND.nextInt(MERCHANT_MAX_TURNS - MERCHANT_MIN_TURNS + 1);

        while (p1.isAlive() && p2.isAlive()) {

            // Merchant arrives
            if (merchantCountdown <= 0) {
                visitMerchant(cur, other);
                merchantCountdown = MERCHANT_MIN_TURNS + RND.nextInt(MERCHANT_MAX_TURNS - MERCHANT_MIN_TURNS + 1);
            }

            // Handcuffed? skip turn
            if (cur.cuffed) {
                System.out.println("\n" + cur.name + " is handcuffed and skips this turn!");
                cur.cuffed = false;
            } else {
                boolean turnOver = false;
                while (!turnOver && p1.isAlive() && p2.isAlive()) {
                    showStatus(cur, other, gun);
                    System.out.println("1) Shoot opponent");
                    System.out.println("2) Shoot yourself (empty chamber = extra action)");
                    System.out.println("3) Use an item");
                    int choice = askInt("> ", 1, 3);

                    if (choice == 1) turnOver = shoot(cur, other, gun, false);
                    else if (choice == 2) turnOver = shoot(cur, other, gun, true);
                    else useItem(cur, other, gun);
                }
            }

            merchantCountdown--;
            Player temp = cur;
            cur = other;
            other = temp;
        }

        Player winner = p1.isAlive() ? p1 : p2;
        System.out.println("\n*** " + winner.name + " WINS! ***");
        System.out.print("\nPress Enter to return to the main menu...");
        IN.nextLine();
    }

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            System.out.println("\n==============================");
            System.out.println(" Welcome to BACKSHOT Roulette!");
            System.out.println("==============================");
            System.out.println("1) Play");
            System.out.println("2) How to Play");
            System.out.println("3) Quit");
            int choice = askInt("> ", 1, 3);

            if (choice == 1) playGame();
            else if (choice == 2) showInstructions();
            else {
                System.out.println("\nThanks for playing. Goodbye!");
                running = false;
            }
        }
    }
}