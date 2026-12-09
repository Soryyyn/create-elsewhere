package io.github.soryyyn.sticky.grease;

/** Added to Create's kinetic block entities: how many more turns the machine's wax grease lasts. */
public interface GreasedMachine {
    float create_sticky$grease();

    void create_sticky$setGrease(float turns);
}
