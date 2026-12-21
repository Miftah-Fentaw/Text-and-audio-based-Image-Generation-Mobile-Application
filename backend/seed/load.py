"""Copies seed/ into the database by hand. Run it from the backend folder:

    venv/bin/python -m seed.load            # add what's missing, as the server does when it starts
    venv/bin/python -m seed.load --update   # write every seed row again from the JSON files

--update overwrites changes made to those rows in the database, but keeps is_enabled.
With Cloudinary set up, pictures still in seed/pictures are then uploaded there, as the server
also does when it starts.
"""
import argparse
import sys

import database
from services import content


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--update", action="store_true", help="write every seed row again from the files")
    options = parser.parse_args()
    database.check_schema()
    with database.SessionLocal() as db:
        added = content.update_all(db) if options.update else content.add_missing(db)
        print("Added " + ", ".join(f"{count} {table}" for table, count in added.items())
              + (". Every seed row was written again." if options.update else "."), flush=True)
        uploaded = content.upload_pictures(db)
    if uploaded:
        print(f"Uploaded {uploaded} pictures to Cloudinary.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
