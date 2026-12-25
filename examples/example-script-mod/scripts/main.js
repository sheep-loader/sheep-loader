// Example Sheep script mod (source repository only; not shipped in release packages).
// Loaded by sheep-api's Nashorn script runtime before LoaderReadyEvent is fired.

Sheep.log("example script loaded for " + Sheep.modId());

var frames = 0;
Sheep.on("loaderReady", function () {
    Sheep.log("LoaderReadyEvent received");
});
Sheep.on("gameReady", function () {
    Sheep.log("GameReadyEvent: loader " + Java.type("sheep.api.SheepApi").loaderVersion());
    Sheep.ui().toast("Example script mod loaded");
});
Sheep.on("frame", function (e) {
    frames++;
    if (frames === 300) {
        Sheep.log("300 frames rendered");
    }
});
// Cancellable before-event: veto player wars against a tag "ZZZ"
Sheep.on("warDeclare", function (e) {
    var player = Sheep.playerCivilization();
    if (player !== null && e.attackerCivId() === player.id()) {
        var target = Sheep.civilization(e.defenderCivId());
        if (target !== null && target.tag() === "ZZZ") {
            e.cancel();
            Sheep.log("cancelled war declaration against ZZZ");
        }
    }
});
Sheep.scheduleSeconds(3.0, function () {
    Sheep.log("3 seconds after script load");
});
