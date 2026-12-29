// Sheep Gauntlet safe script probe (ES5 syntax for JRE 8 Nashorn, sandbox-compatible).
// Loaded by sheep-api before LoaderReadyEvent; no game state is modified.
Sheep.log("[GAUNTLET][PASS] script.loaded id=" + Sheep.modId() + " script=" + Sheep.scriptId());

var loaderReadySub = Sheep.on("loaderReady", function () {
    Sheep.log("[GAUNTLET][PASS] script.listener.loaderReady");
});

var gameReadySub = Sheep.on("gameReady", function () {
    Sheep.log("[GAUNTLET][PASS] script.listener.gameReady");
});

var frameSub = Sheep.on("frame", function (e) {
    if (Number(e.frame()) === 1) {
        Sheep.log("[GAUNTLET][PASS] script.listener.frame frame=1");
        frameSub.close();
    }
});
