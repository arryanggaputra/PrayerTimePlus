require 'xcodeproj'

project_path = 'prayertimeplus.xcodeproj'
project = Xcodeproj::Project.open(project_path)
target_name = 'prayertimeplus'
file_path = 'prayertimeplus/adzan_short.caf'

target = project.targets.find { |t| t.name == target_name }
if target.nil?
  puts "Target #{target_name} not found"
  exit 1
end

# Try to find existing file reference matching the path
file_ref = project.files.find { |f| f.path == file_path || f.path == "adzan_notification.mp3" }

if file_ref
  puts "Found existing file reference: #{file_ref.path}"
else
  # Add to main group with explicit path if not found
  # Note: If the group 'prayertimeplus' is synced, we might need to be careful.
  # But adding a reference to the main group pointing to the file usually works for linking.
  puts "Creating new file reference..."
  file_ref = project.main_group.new_reference(file_path)
end

# Add to target resources build phase
resources_phase = target.resources_build_phase
existing_build_file = resources_phase.files.find { |bf| bf.file_ref == file_ref }

if existing_build_file
  puts "File already in resources build phase"
else
  resources_phase.add_file_reference(file_ref)
  puts "Added file to resources build phase"
end

project.save
puts "Project saved successfully"
