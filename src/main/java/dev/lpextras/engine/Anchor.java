package dev.lpextras.engine;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Ponto onde uma tag animada é ancorada (um jogador ou uma posição fixa de pré-visualização). */
public interface Anchor {

    /** A âncora ainda existe? Se false, o rig é destruído. */
    boolean valid();

    /** Base da tag (parte de baixo do texto), em coordenadas do mundo, sem rotação. */
    Location base();

    /** false = esconde tudo (morto, invisível, espectador...). */
    boolean visible();

    /** true = esconde só temporariamente (ex.: agachado). */
    boolean dimmed();

    /** Jogador dono (null em pré-visualizações). */
    Player owner();

    final class PlayerAnchor implements Anchor {
        private final Player player;
        private final double offset;
        private final boolean hideSneaking;

        public PlayerAnchor(Player player, double offset, boolean hideSneaking) {
            this.player = player;
            this.offset = offset;
            this.hideSneaking = hideSneaking;
        }

        @Override
        public boolean valid() {
            return player.isOnline() && org.bukkit.Bukkit.getPlayer(player.getUniqueId()) == player;
        }

        @Override
        public Location base() {
            Location l = player.getLocation();
            l.add(0, player.getHeight() + offset, 0);
            l.setYaw(0);
            l.setPitch(0);
            return l;
        }

        /**
         * Onde o cliente coloca um passageiro do jogador: pés + altura atual da hitbox (acompanha
         * agachar, nadar, planar e o atributo de escala), sem rotação.
         */
        public Location mountPoint() {
            Location l = player.getLocation();
            l.add(0, player.getHeight(), 0);
            l.setYaw(0);
            l.setPitch(0);
            return l;
        }

        @Override
        public boolean visible() {
            if (player.isDead() || !player.isValid()) return false;
            if (player.getGameMode() == org.bukkit.GameMode.SPECTATOR) return false;
            if (player.isInvisible()) return false;
            return !player.isSleeping();
        }

        @Override
        public boolean dimmed() {
            return hideSneaking && player.isSneaking();
        }

        @Override
        public Player owner() {
            return player;
        }

        /** Altura extra acima da cabeça (blocos). */
        public double offset() {
            return offset;
        }
    }

    final class FixedAnchor implements Anchor {
        private final Location location;
        private final Player viewer;
        private final long expiresAt;

        public FixedAnchor(Location location, Player viewer, long expiresAt) {
            this.location = location.clone();
            this.location.setYaw(0);
            this.location.setPitch(0);
            this.viewer = viewer;
            this.expiresAt = expiresAt;
        }

        @Override
        public boolean valid() {
            if (viewer == null) return System.currentTimeMillis() < expiresAt; // autoteste (sem observador)
            return viewer.isOnline() && System.currentTimeMillis() < expiresAt
                    && viewer.getWorld().equals(location.getWorld());
        }

        @Override
        public Location base() {
            return location.clone();
        }

        @Override
        public boolean visible() {
            return true;
        }

        @Override
        public boolean dimmed() {
            return false;
        }

        @Override
        public Player owner() {
            return null;
        }

        public Player viewer() {
            return viewer;
        }
    }
}
