#!/system/bin/sh
# Revert only the mapping owned by Enhanced, never an unrelated user choice.
if [ "$(settings get global dds_shot_restore_ai)" = 2 ]; then
  case "$(settings get system KEY_AI_APP)" in
    io.github.bestoko.ddsshot|io.github.bestoko.ddsshot.enhanced)
      if [ "$(settings get system KEY_AI_MODEL)" = 1 ]; then
        settings put system KEY_AI_MODEL 2
      fi ;;
  esac
  settings delete global dds_shot_restore_ai
fi
