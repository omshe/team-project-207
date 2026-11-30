package interface_adapter.game;

/**
 * Which animation the view should play for the player. The view decides what each one looks like.
 */
public enum PlayerAnimation {
    IDLE,
    WALK,
    /** Played while a hit knocks the player back, to show that damage was taken. */
    HURT
}
